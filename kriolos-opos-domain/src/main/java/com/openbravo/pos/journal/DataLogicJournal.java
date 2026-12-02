/*
 * Copyright (C) 2026 KriolOS
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.openbravo.pos.journal;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.Session;
import com.openbravo.data.loader.Transaction;
import com.openbravo.pos.spi.journal.JournalChainVerificationResult;
import com.openbravo.pos.spi.journal.JournalEntry;
import com.openbravo.pos.spi.journal.JournalQuery;
import com.openbravo.pos.spi.journal.JournalService;
import com.openbravo.pos.spi.journal.RecordJournalEventCommand;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Append-only, tamper-evident JDBC implementation of {@link JournalService} backed by {@code pos_journal}.
 * <p>
 * Core guarantees:
 * <ul>
 *   <li><b>Append-Only</b>: Exposes only {@code INSERT} and {@code SELECT} operations.</li>
 *   <li><b>ACID Composable</b>: Synchronous {@link #record} participates in the caller's active
 *       {@link Session} {@link Transaction} when present (committing or rolling back atomically).</li>
 *   <li><b>SHA-256 Chain</b>: Each entry computes {@code entry_hash = SHA-256(prev_hash|event_id|event_type|occurred_at_ms|user_id|terminal_id|store_id|entity_id|payload_json)}
 *       and {@link #verifyChain()} detects any out-of-band modification or row deletion.</li>
 *   <li><b>Non-Blocking Async Buffer</b>: {@link #recordAsync} enqueues observational events into a
 *       lock-free queue drained in batches on {@link #flush()} or {@link #close()}.</li>
 * </ul>
 */
public class DataLogicJournal implements JournalService {

    private static final Logger LOGGER = Logger.getLogger(DataLogicJournal.class.getName());
    private static final int DEFAULT_MAX_BUFFER_SIZE = 4096;

    private final Session session;
    private final ConcurrentLinkedQueue<RecordJournalEventCommand> asyncQueue = new ConcurrentLinkedQueue<>();
    private final AtomicBoolean flushing = new AtomicBoolean(false);
    private final int maxBufferSize;

    public DataLogicJournal(Session session) {
        this(session, DEFAULT_MAX_BUFFER_SIZE);
    }

    public DataLogicJournal(Session session, int maxBufferSize) {
        this.session = Objects.requireNonNull(session, "session must not be null");
        this.maxBufferSize = Math.max(16, maxBufferSize);
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public synchronized JournalEntry record(RecordJournalEventCommand cmd) {
        Objects.requireNonNull(cmd, "command must not be null");
        try {
            return inTransaction(() -> appendEntry(cmd));
        } catch (BasicException ex) {
            throw new IllegalStateException("Failed to append journal event " + cmd.eventType(), ex);
        }
    }

    @Override
    public void recordAsync(RecordJournalEventCommand cmd) {
        if (cmd == null) {
            return;
        }
        if (asyncQueue.size() >= maxBufferSize) {
            flush();
        }
        asyncQueue.offer(cmd);
    }

    @Override
    public void flush() {
        if (asyncQueue.isEmpty() || !flushing.compareAndSet(false, true)) {
            return;
        }
        try {
            List<RecordJournalEventCommand> batch = new ArrayList<>();
            RecordJournalEventCommand item;
            while ((item = asyncQueue.poll()) != null) {
                batch.add(item);
            }
            if (batch.isEmpty()) {
                return;
            }
            synchronized (this) {
                inTransaction(() -> {
                    for (RecordJournalEventCommand cmd : batch) {
                        appendEntry(cmd);
                    }
                    return null;
                });
            }
        } catch (BasicException ex) {
            LOGGER.log(Level.WARNING, "Failed to flush asynchronous audit journal batch", ex);
        } finally {
            flushing.set(false);
        }
    }

    @Override
    public List<JournalEntry> queryEvents(JournalQuery query) {
        JournalQuery q = query == null ? JournalQuery.recent(JournalQuery.DEFAULT_LIMIT) : query;
        StringBuilder sql = new StringBuilder(
                "SELECT event_id, event_type, occurred_at, user_id, terminal_id, store_id, "
                        + "entity_id, payload_json, prev_hash, entry_hash FROM pos_journal WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (q.eventType() != null && !q.eventType().isBlank()) {
            sql.append(" AND event_type = ?");
            params.add(q.eventType().trim());
        }
        if (q.userId() != null && !q.userId().isBlank()) {
            sql.append(" AND user_id = ?");
            params.add(q.userId().trim());
        }
        if (q.terminalId() != null && !q.terminalId().isBlank()) {
            sql.append(" AND terminal_id = ?");
            params.add(q.terminalId().trim());
        }
        if (q.storeId() != null && !q.storeId().isBlank()) {
            sql.append(" AND store_id = ?");
            params.add(q.storeId().trim());
        }
        if (q.entityId() != null && !q.entityId().isBlank()) {
            sql.append(" AND entity_id = ?");
            params.add(q.entityId().trim());
        }
        if (q.from() != null) {
            sql.append(" AND occurred_at >= ?");
            params.add(Timestamp.from(q.from()));
        }
        if (q.to() != null) {
            sql.append(" AND occurred_at <= ?");
            params.add(Timestamp.from(q.to()));
        }
        sql.append(" ORDER BY occurred_at DESC, event_id DESC");

        try (PreparedStatement ps = session.getConnection().prepareStatement(sql.toString())) {
            ps.setMaxRows(q.limit());
            for (int i = 0; i < params.size(); i++) {
                Object param = params.get(i);
                if (param instanceof Timestamp ts) {
                    ps.setTimestamp(i + 1, ts);
                } else {
                    ps.setString(i + 1, String.valueOf(param));
                }
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<JournalEntry> results = new ArrayList<>();
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
                return List.copyOf(results);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to query pos_journal", ex);
        }
    }

    @Override
    public JournalChainVerificationResult verifyChain() {
        String sql = "SELECT event_id, event_type, occurred_at, user_id, terminal_id, store_id, "
                + "entity_id, payload_json, prev_hash, entry_hash "
                + "FROM pos_journal ORDER BY occurred_at ASC, event_id ASC";
        try (PreparedStatement ps = session.getConnection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            String expectedPrevHash = JournalEntry.GENESIS_HASH;
            long count = 0L;
            while (rs.next()) {
                JournalEntry entry = mapRow(rs);
                count++;
                String actualPrev = entry.prevHash() == null ? JournalEntry.GENESIS_HASH : entry.prevHash();
                if (!expectedPrevHash.equals(actualPrev)) {
                    return JournalChainVerificationResult.broken(
                            count,
                            entry.eventId(),
                            "Broken prev_hash link: expected " + expectedPrevHash + " but found " + actualPrev);
                }
                String recomputed = computeHash(
                        actualPrev,
                        entry.eventId(),
                        entry.eventType(),
                        entry.occurredAt(),
                        entry.userId(),
                        entry.terminalId(),
                        entry.storeId(),
                        entry.entityId(),
                        entry.payloadJson());
                if (!recomputed.equals(entry.entryHash())) {
                    return JournalChainVerificationResult.broken(
                            count,
                            entry.eventId(),
                            "Hash mismatch: stored payload or metadata was altered");
                }
                expectedPrevHash = entry.entryHash();
            }
            return JournalChainVerificationResult.ok(count);
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to verify pos_journal hash chain", ex);
        }
    }

    private JournalEntry appendEntry(RecordJournalEventCommand cmd) throws BasicException {
        LatestChainHead head = findLatestChainHead();
        // Ensure strictly monotonic millisecond timestamp so chain ordering (occurred_at ASC) is deterministic
        long candidateMs = cmd.occurredAt().toEpochMilli();
        if (head.occurredAtMs() >= candidateMs) {
            candidateMs = head.occurredAtMs() + 1L;
        }
        Instant occurredAt = Instant.ofEpochMilli(candidateMs);
        String prevHash = head.entryHash();
        String entryHash = computeHash(
                prevHash,
                cmd.eventId(),
                cmd.eventType(),
                occurredAt,
                cmd.userId(),
                cmd.terminalId(),
                cmd.storeId(),
                cmd.entityId(),
                cmd.payloadJson());

        String sql = "INSERT INTO pos_journal "
                + "(event_id, event_type, occurred_at, user_id, terminal_id, store_id, "
                + "entity_id, payload_json, prev_hash, entry_hash) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = session.getConnection().prepareStatement(sql)) {
            ps.setString(1, cmd.eventId());
            ps.setString(2, cmd.eventType());
            ps.setTimestamp(3, Timestamp.from(occurredAt));
            ps.setString(4, cmd.userId());
            ps.setString(5, cmd.terminalId());
            ps.setString(6, cmd.storeId());
            if (cmd.entityId() == null) {
                ps.setNull(7, Types.VARCHAR);
            } else {
                ps.setString(7, cmd.entityId());
            }
            ps.setString(8, cmd.payloadJson());
            ps.setString(9, prevHash);
            ps.setString(10, entryHash);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new BasicException("Failed to insert pos_journal row", ex);
        }

        return new JournalEntry(
                cmd.eventId(),
                cmd.eventType(),
                occurredAt,
                cmd.userId(),
                cmd.terminalId(),
                cmd.storeId(),
                cmd.entityId(),
                cmd.payloadJson(),
                prevHash,
                entryHash);
    }

    private LatestChainHead findLatestChainHead() throws BasicException {
        String sql = "SELECT occurred_at, entry_hash FROM pos_journal ORDER BY occurred_at DESC, event_id DESC";
        try (PreparedStatement ps = session.getConnection().prepareStatement(sql)) {
            ps.setMaxRows(1);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Instant ts = readInstant(rs, 1);
                    return new LatestChainHead(ts != null ? ts.toEpochMilli() : 0L, rs.getString(2));
                }
                return new LatestChainHead(Long.MIN_VALUE, JournalEntry.GENESIS_HASH);
            }
        } catch (SQLException ex) {
            throw new BasicException("Failed to query latest pos_journal chain head", ex);
        }
    }

    private record LatestChainHead(long occurredAtMs, String entryHash) {
    }

    static String computeHash(
            String prevHash,
            String eventId,
            String eventType,
            Instant occurredAt,
            String userId,
            String terminalId,
            String storeId,
            String entityId,
            String payloadJson
    ) {
        String canonical = String.join("|",
                prevHash == null ? JournalEntry.GENESIS_HASH : prevHash,
                eventId,
                eventType,
                Long.toString(occurredAt.toEpochMilli()),
                userId,
                terminalId,
                storeId,
                entityId == null ? "" : entityId,
                payloadJson);
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 not available", ex);
        }
    }

    private static JournalEntry mapRow(ResultSet rs) throws SQLException {
        Instant occurredAt = readInstant(rs, "occurred_at");
        return new JournalEntry(
                rs.getString("event_id"),
                rs.getString("event_type"),
                occurredAt != null ? occurredAt : Instant.EPOCH,
                rs.getString("user_id"),
                rs.getString("terminal_id"),
                rs.getString("store_id"),
                rs.getString("entity_id"),
                rs.getString("payload_json"),
                rs.getString("prev_hash"),
                rs.getString("entry_hash"));
    }

    private static Instant readInstant(ResultSet rs, String column) throws SQLException {
        try {
            Timestamp ts = rs.getTimestamp(column);
            return ts != null ? Instant.ofEpochMilli(ts.getTime()) : null;
        } catch (SQLException ex) {
            return parseRawTimestamp(rs.getObject(column));
        }
    }

    private static Instant readInstant(ResultSet rs, int index) throws SQLException {
        try {
            Timestamp ts = rs.getTimestamp(index);
            return ts != null ? Instant.ofEpochMilli(ts.getTime()) : null;
        } catch (SQLException ex) {
            return parseRawTimestamp(rs.getObject(index));
        }
    }

    private static Instant parseRawTimestamp(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof Timestamp ts) {
            return Instant.ofEpochMilli(ts.getTime());
        }
        if (raw instanceof Number n) {
            return Instant.ofEpochMilli(n.longValue());
        }
        String text = raw.toString().trim();
        if (text.isEmpty()) {
            return null;
        }
        if (text.matches("-?\\d+")) {
            return Instant.ofEpochMilli(Long.parseLong(text));
        }
        try {
            return Instant.parse(text);
        } catch (Exception ignored) {
            return Timestamp.valueOf(text).toInstant();
        }
    }

    private <T> T inTransaction(TransactionalWork<T> work) throws BasicException {
        if (session.isTransaction()) {
            return work.run();
        }
        Transaction<T> tx = new Transaction<>(session) {
            @Override
            protected T transact() throws BasicException {
                return work.run();
            }
        };
        return tx.execute();
    }

    @FunctionalInterface
    private interface TransactionalWork<T> {
        T run() throws BasicException;
    }
}
