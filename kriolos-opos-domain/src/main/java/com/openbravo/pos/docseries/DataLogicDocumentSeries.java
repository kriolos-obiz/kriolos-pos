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
package com.openbravo.pos.docseries;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.Session;
import com.openbravo.data.loader.Transaction;
import com.openbravo.pos.container.BeanFactoryDataSingle;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * JDBC implementation of {@link DocumentSeriesService} operating over a KriolOS {@link Session}.
 * <p>
 * All mutating operations participate in the caller's active {@link Transaction} when present
 * (guaranteeing gapless rollback if a surrounding checkout fails), or execute in their own
 * transaction when invoked standalone.
 */
public class DataLogicDocumentSeries extends BeanFactoryDataSingle implements DocumentSeriesService {

    private static final String SELECT_COLUMNS =
            "id, company_id, store_id, terminal_id, locale_code, doc_type, code, name, "
                    + "prefix_template, suffix_template, separator_char, padding_digits, "
                    + "start_number, end_number, current_index, increment_by, reset_policy, last_reset_date, "
                    + "fiscal_certification_code, registration_status, registered_at, "
                    + "is_gapless_mandatory, requires_crypto_hash, start_date, end_date, active, "
                    + "created_at, updated_at";

    private Session session;
    private DocumentSeriesPresetRegistry presetRegistry = DocumentSeriesPresetRegistry.createDefault();

    public DataLogicDocumentSeries() {
    }

    public DataLogicDocumentSeries(Session session) {
        this.session = Objects.requireNonNull(session, "session must not be null");
    }

    @Override
    public void init(Session s) {
        this.session = Objects.requireNonNull(s, "session must not be null");
    }

    public void setPresetRegistry(DocumentSeriesPresetRegistry presetRegistry) {
        this.presetRegistry = Objects.requireNonNull(presetRegistry, "presetRegistry must not be null");
    }

    @Override
    public DocumentSeriesInfo create(CreateDocumentSeriesCommand cmd) throws BasicException {
        Objects.requireNonNull(cmd, "command must not be null");
        return inTransaction(() -> {
            Instant now = Instant.now();
            String sql = "INSERT INTO doc_series (" + SELECT_COLUMNS + ") "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = connection().prepareStatement(sql)) {
                ps.setString(1, cmd.id());
                ps.setString(2, cmd.companyId());
                ps.setString(3, cmd.storeId());
                ps.setString(4, cmd.terminalId());
                ps.setString(5, cmd.localeCode());
                ps.setString(6, cmd.docType());
                ps.setString(7, cmd.code());
                ps.setString(8, cmd.name());
                setNullableString(ps, 9, cmd.prefixTemplate());
                setNullableString(ps, 10, cmd.suffixTemplate());
                ps.setString(11, cmd.separatorChar());
                ps.setInt(12, cmd.paddingDigits());
                ps.setLong(13, cmd.startNumber());
                setNullableLong(ps, 14, cmd.endNumber());
                ps.setLong(15, 0L);
                ps.setInt(16, cmd.incrementBy());
                ps.setString(17, cmd.resetPolicy().name());
                setNullableTimestamp(ps, 18, null);
                setNullableString(ps, 19, cmd.fiscalCertificationCode());
                ps.setString(20, cmd.registrationStatus().name());
                Instant registeredAt = cmd.registrationStatus() == RegistrationStatus.REGISTERED ? now : null;
                setNullableTimestamp(ps, 21, registeredAt);
                ps.setBoolean(22, cmd.gaplessMandatory());
                ps.setBoolean(23, cmd.requiresCryptoHash());
                setNullableTimestamp(ps, 24, cmd.startDate());
                setNullableTimestamp(ps, 25, cmd.endDate());
                ps.setBoolean(26, cmd.active());
                ps.setTimestamp(27, Timestamp.from(now));
                ps.setTimestamp(28, Timestamp.from(now));
                ps.executeUpdate();
            } catch (SQLException ex) {
                throw new BasicException("Failed to create document series '" + cmd.code() + "'", ex);
            }
            return findByIdInternal(cmd.id())
                    .orElseThrow(() -> new DocumentSeriesException(
                            DocumentSeriesException.ErrorCode.NOT_FOUND,
                            "Created document series not found: " + cmd.id()));
        });
    }

    @Override
    public DocumentSeriesInfo update(UpdateDocumentSeriesCommand cmd) throws BasicException {
        Objects.requireNonNull(cmd, "command must not be null");
        return inTransaction(() -> {
            DocumentSeriesInfo existing = findByIdForUpdate(cmd.seriesId())
                    .orElseThrow(() -> new DocumentSeriesException(
                            DocumentSeriesException.ErrorCode.NOT_FOUND,
                            "Document series not found: " + cmd.seriesId()));

            if (existing.isUsed()) {
                assertNoStructuralMutation(existing, cmd);
                if (cmd.endNumber() != null && existing.endNumber() != null && cmd.endNumber() < existing.endNumber()) {
                    throw new DocumentSeriesException(
                            DocumentSeriesException.ErrorCode.IMMUTABLE_USED_SERIES,
                            "Cannot reduce end_number of used series '" + existing.code() + "'");
                }
                if (cmd.endNumber() != null && cmd.endNumber() < existing.currentIndex()) {
                    throw new DocumentSeriesException(
                            DocumentSeriesException.ErrorCode.IMMUTABLE_USED_SERIES,
                            "end_number cannot be lower than current_index (" + existing.currentIndex() + ")");
                }
            }

            String name = cmd.name() != null ? cmd.name().trim() : existing.name();
            String prefix = cmd.prefixTemplate() != null ? cmd.prefixTemplate() : existing.prefixTemplate();
            String suffix = cmd.suffixTemplate() != null ? cmd.suffixTemplate() : existing.suffixTemplate();
            String sep = cmd.separatorChar() != null ? cmd.separatorChar() : existing.separatorChar();
            int padding = cmd.paddingDigits() != null ? cmd.paddingDigits() : existing.paddingDigits();
            long startNum = cmd.startNumber() != null ? cmd.startNumber() : existing.startNumber();
            Long endNum = cmd.endNumber() != null ? cmd.endNumber() : existing.endNumber();
            int incBy = cmd.incrementBy() != null ? cmd.incrementBy() : existing.incrementBy();
            ResetPolicy policy = cmd.resetPolicy() != null ? cmd.resetPolicy() : existing.resetPolicy();
            Instant startDate = cmd.startDate() != null ? cmd.startDate() : existing.startDate();
            Instant endDate = cmd.endDate() != null ? cmd.endDate() : existing.endDate();
            boolean active = cmd.active() != null ? cmd.active() : existing.active();
            Instant now = Instant.now();

            String sql = "UPDATE doc_series SET name = ?, prefix_template = ?, suffix_template = ?, "
                    + "separator_char = ?, padding_digits = ?, start_number = ?, end_number = ?, "
                    + "increment_by = ?, reset_policy = ?, start_date = ?, end_date = ?, active = ?, updated_at = ? "
                    + "WHERE id = ?";
            try (PreparedStatement ps = connection().prepareStatement(sql)) {
                ps.setString(1, name);
                setNullableString(ps, 2, prefix);
                setNullableString(ps, 3, suffix);
                ps.setString(4, sep);
                ps.setInt(5, padding);
                ps.setLong(6, startNum);
                setNullableLong(ps, 7, endNum);
                ps.setInt(8, incBy);
                ps.setString(9, policy.name());
                setNullableTimestamp(ps, 10, startDate);
                setNullableTimestamp(ps, 11, endDate);
                ps.setBoolean(12, active);
                ps.setTimestamp(13, Timestamp.from(now));
                ps.setString(14, existing.id());
                ps.executeUpdate();
            } catch (SQLException ex) {
                throw new BasicException("Failed to update document series: " + existing.id(), ex);
            }
            return findByIdInternal(existing.id()).orElseThrow();
        });
    }

    @Override
    public DocumentSeriesInfo setActive(SetDocumentSeriesActiveCommand cmd) throws BasicException {
        Objects.requireNonNull(cmd, "command must not be null");
        return inTransaction(() -> {
            DocumentSeriesInfo existing = findByIdForUpdate(cmd.seriesId())
                    .orElseThrow(() -> new DocumentSeriesException(
                            DocumentSeriesException.ErrorCode.NOT_FOUND,
                            "Document series not found: " + cmd.seriesId()));

            String sql = "UPDATE doc_series SET active = ?, updated_at = ? WHERE id = ?";
            try (PreparedStatement ps = connection().prepareStatement(sql)) {
                ps.setBoolean(1, cmd.active());
                ps.setTimestamp(2, Timestamp.from(Instant.now()));
                ps.setString(3, existing.id());
                ps.executeUpdate();
            } catch (SQLException ex) {
                throw new BasicException("Failed to update active flag for series: " + existing.id(), ex);
            }
            return findByIdInternal(existing.id()).orElseThrow();
        });
    }

    @Override
    public void delete(String seriesId) throws BasicException {
        if (seriesId == null || seriesId.isBlank()) {
            throw new IllegalArgumentException("seriesId must not be blank");
        }
        inTransaction(() -> {
            DocumentSeriesInfo existing = findByIdForUpdate(seriesId.trim())
                    .orElseThrow(() -> new DocumentSeriesException(
                            DocumentSeriesException.ErrorCode.NOT_FOUND,
                            "Document series not found: " + seriesId));
            if (existing.isUsed()) {
                throw new DocumentSeriesException(
                        DocumentSeriesException.ErrorCode.IMMUTABLE_USED_SERIES,
                        "Cannot delete used document series '" + existing.code()
                                + "' (current_index=" + existing.currentIndex()
                                + "). Set active = false instead.");
            }
            try (PreparedStatement ps = connection().prepareStatement("DELETE FROM doc_series WHERE id = ?")) {
                ps.setString(1, existing.id());
                ps.executeUpdate();
            } catch (SQLException ex) {
                throw new BasicException("Failed to delete document series: " + existing.id(), ex);
            }
            return null;
        });
    }

    @Override
    public Optional<DocumentSeriesInfo> findById(String seriesId) throws BasicException {
        if (seriesId == null || seriesId.isBlank()) {
            return Optional.empty();
        }
        return findByIdInternal(seriesId.trim());
    }

    @Override
    public List<DocumentSeriesInfo> listAll() throws BasicException {
        String sql = "SELECT " + SELECT_COLUMNS + " FROM doc_series ORDER BY doc_type, company_id, store_id, terminal_id, code";
        try (PreparedStatement ps = connection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return readAll(rs);
        } catch (SQLException ex) {
            throw new BasicException("Failed to list document series", ex);
        }
    }

    @Override
    public List<DocumentSeriesInfo> listByDocType(String docType) throws BasicException {
        if (docType == null || docType.isBlank()) {
            return List.of();
        }
        String sql = "SELECT " + SELECT_COLUMNS
                + " FROM doc_series WHERE doc_type = ? ORDER BY company_id, store_id, terminal_id, code";
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setString(1, docType.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return readAll(rs);
            }
        } catch (SQLException ex) {
            throw new BasicException("Failed to list document series for docType=" + docType, ex);
        }
    }

    @Override
    public Optional<DocumentSeriesInfo> resolveActiveSeries(AllocateDocumentNumberCommand cmd) throws BasicException {
        Objects.requireNonNull(cmd, "command must not be null");
        String sql = "SELECT " + SELECT_COLUMNS + " FROM doc_series "
                + "WHERE company_id = ? AND doc_type = ? AND active = TRUE "
                + "AND ("
                + "  (store_id = ? AND terminal_id = ?) "
                + "  OR (store_id = ? AND terminal_id = ?) "
                + "  OR (store_id = ? AND terminal_id = ?)"
                + ")";
        List<DocumentSeriesInfo> candidates;
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setString(1, cmd.companyId());
            ps.setString(2, cmd.docType());
            ps.setString(3, cmd.storeId());
            ps.setString(4, cmd.terminalId());
            ps.setString(5, cmd.storeId());
            ps.setString(6, DocumentSeriesInfo.ALL_TERMINALS);
            ps.setString(7, DocumentSeriesInfo.ALL_STORES);
            ps.setString(8, DocumentSeriesInfo.ALL_TERMINALS);
            try (ResultSet rs = ps.executeQuery()) {
                candidates = readAll(rs);
            }
        } catch (SQLException ex) {
            throw new BasicException("Failed to resolve active document series for " + cmd.docType(), ex);
        }

        return candidates.stream()
                .filter(s -> s.isWithinValidityWindow(cmd.timestamp()))
                .max(Comparator
                        .comparingInt((DocumentSeriesInfo s) -> specificityScore(s, cmd))
                        .thenComparing(s -> s.registrationStatus().isIssuable())
                        .thenComparing(DocumentSeriesInfo::createdAt));
    }

    @Override
    public Optional<IssuedDocumentNumber> previewNextNumber(AllocateDocumentNumberCommand cmd) throws BasicException {
        Optional<DocumentSeriesInfo> resolved = resolveActiveSeries(cmd);
        if (resolved.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(DocumentSeriesFormatter.computeNext(resolved.get(), cmd.timestamp(), cmd.zoneId()));
    }

    @Override
    public IssuedDocumentNumber allocateNext(AllocateDocumentNumberCommand cmd) throws BasicException {
        return tryAllocateNext(cmd)
                .orElseThrow(() -> new DocumentSeriesException(
                        DocumentSeriesException.ErrorCode.NOT_FOUND,
                        "No active document series found for docType='" + cmd.docType()
                                + "', company='" + cmd.companyId()
                                + "', store='" + cmd.storeId()
                                + "', terminal='" + cmd.terminalId() + "'"));
    }

    @Override
    public Optional<IssuedDocumentNumber> tryAllocateNext(AllocateDocumentNumberCommand cmd) throws BasicException {
        Objects.requireNonNull(cmd, "command must not be null");
        return inTransaction(() -> {
            Optional<DocumentSeriesInfo> candidate = resolveActiveSeries(cmd);
            if (candidate.isEmpty()) {
                return Optional.empty();
            }
            DocumentSeriesInfo locked = findByIdForUpdate(candidate.get().id())
                    .orElseThrow(() -> new DocumentSeriesException(
                            DocumentSeriesException.ErrorCode.NOT_FOUND,
                            "Document series disappeared during allocation: " + candidate.get().id()));

            IssuedDocumentNumber issued = DocumentSeriesFormatter.computeNext(locked, cmd.timestamp(), cmd.zoneId());
            Instant newLastResetDate = (locked.currentIndex() == 0 || issued.wasReset())
                    ? issued.issuedAt()
                    : locked.lastResetDate();

            String sql = "UPDATE doc_series SET current_index = ?, last_reset_date = ?, updated_at = ? WHERE id = ?";
            try (PreparedStatement ps = connection().prepareStatement(sql)) {
                ps.setLong(1, issued.sequenceNumber());
                setNullableTimestamp(ps, 2, newLastResetDate);
                ps.setTimestamp(3, Timestamp.from(Instant.now()));
                ps.setString(4, locked.id());
                ps.executeUpdate();
            } catch (SQLException ex) {
                throw new BasicException("Failed to advance sequence for series: " + locked.id(), ex);
            }
            return Optional.of(issued);
        });
    }

    @Override
    public List<DocumentSeriesInfo> bootstrapLocale(BootstrapLocaleSeriesCommand cmd) throws BasicException {
        Objects.requireNonNull(cmd, "command must not be null");
        DocumentSeriesPresetProvider provider = presetRegistry.find(cmd.localeCode())
                .orElseThrow(() -> new DocumentSeriesException(
                        DocumentSeriesException.ErrorCode.NOT_FOUND,
                        "No document series preset provider found for locale: " + cmd.localeCode()));

        List<CreateDocumentSeriesCommand> presets = provider.buildPresets(cmd);
        return inTransaction(() -> {
            List<DocumentSeriesInfo> created = new ArrayList<>();
            for (CreateDocumentSeriesCommand preset : presets) {
                if (!existsByScopeAndCode(
                        preset.companyId(), preset.storeId(), preset.terminalId(),
                        preset.docType(), preset.code())) {
                    created.add(create(preset));
                }
            }
            return List.copyOf(created);
        });
    }

    @Override
    public DocumentSeriesInfo registerManually(RegisterDocumentSeriesCommand cmd) throws BasicException {
        Objects.requireNonNull(cmd, "command must not be null");
        return inTransaction(() -> {
            DocumentSeriesInfo existing = findByIdForUpdate(cmd.seriesId())
                    .orElseThrow(() -> new DocumentSeriesException(
                            DocumentSeriesException.ErrorCode.NOT_FOUND,
                            "Document series not found: " + cmd.seriesId()));

            String sql = "UPDATE doc_series SET fiscal_certification_code = ?, registration_status = ?, "
                    + "registered_at = ?, updated_at = ? WHERE id = ?";
            try (PreparedStatement ps = connection().prepareStatement(sql)) {
                setNullableString(ps, 1, cmd.fiscalCertificationCode());
                ps.setString(2, cmd.registrationStatus().name());
                setNullableTimestamp(ps, 3, cmd.registeredAt());
                ps.setTimestamp(4, Timestamp.from(Instant.now()));
                ps.setString(5, existing.id());
                ps.executeUpdate();
            } catch (SQLException ex) {
                throw new BasicException("Failed to register document series: " + existing.id(), ex);
            }
            return findByIdInternal(existing.id()).orElseThrow();
        });
    }

    @Override
    public DocumentSeriesInfo registerWithFiscalAuthority(String seriesId, FiscalSeriesRegistrationPort port)
            throws BasicException {
        Objects.requireNonNull(port, "port must not be null");
        DocumentSeriesInfo existing = findById(seriesId)
                .orElseThrow(() -> new DocumentSeriesException(
                        DocumentSeriesException.ErrorCode.NOT_FOUND,
                        "Document series not found: " + seriesId));

        FiscalSeriesRegistrationPort.RegistrationResult result = port.registerSeries(existing);
        return registerManually(new RegisterDocumentSeriesCommand(
                existing.id(),
                result.fiscalCertificationCode(),
                result.status(),
                result.registeredAt()));
    }

    @Override
    public void addTicketReference(TicketReference reference) throws BasicException {
        Objects.requireNonNull(reference, "reference must not be null");
        inTransaction(() -> {
            String sql = "INSERT INTO ticket_references "
                    + "(id, ticket_id, ref_ticket_id, ref_doc_type, ref_doc_number, ref_doc_date, relation_type, created_at) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = connection().prepareStatement(sql)) {
                ps.setString(1, reference.id());
                ps.setString(2, reference.ticketId());
                setNullableString(ps, 3, reference.refTicketId());
                ps.setString(4, reference.refDocType());
                ps.setString(5, reference.refDocNumber());
                setNullableTimestamp(ps, 6, reference.refDocDate());
                ps.setString(7, reference.relationType().name());
                ps.setTimestamp(8, Timestamp.from(reference.createdAt()));
                ps.executeUpdate();
            } catch (SQLException ex) {
                throw new BasicException("Failed to insert ticket reference for ticket " + reference.ticketId(), ex);
            }
            return null;
        });
    }

    @Override
    public List<TicketReference> findTicketReferences(String ticketId) throws BasicException {
        if (ticketId == null || ticketId.isBlank()) {
            return List.of();
        }
        String sql = "SELECT id, ticket_id, ref_ticket_id, ref_doc_type, ref_doc_number, ref_doc_date, "
                + "relation_type, created_at FROM ticket_references WHERE ticket_id = ? ORDER BY created_at, id";
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setString(1, ticketId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                List<TicketReference> refs = new ArrayList<>();
                while (rs.next()) {
                    refs.add(new TicketReference(
                            rs.getString("id"),
                            rs.getString("ticket_id"),
                            rs.getString("ref_ticket_id"),
                            rs.getString("ref_doc_type"),
                            rs.getString("ref_doc_number"),
                            readInstant(rs, "ref_doc_date"),
                            TicketReferenceRelation.fromCode(rs.getString("relation_type")),
                            readInstant(rs, "created_at")
                    ));
                }
                return List.copyOf(refs);
            }
        } catch (SQLException ex) {
            throw new BasicException("Failed to load ticket references for ticket " + ticketId, ex);
        }
    }

    @Override
    public void deleteTicketReferences(String ticketId) throws BasicException {
        if (ticketId == null || ticketId.isBlank()) {
            return;
        }
        inTransaction(() -> {
            try (PreparedStatement ps = connection().prepareStatement(
                    "DELETE FROM ticket_references WHERE ticket_id = ?")) {
                ps.setString(1, ticketId.trim());
                ps.executeUpdate();
            } catch (SQLException ex) {
                throw new BasicException("Failed to delete ticket references for ticket " + ticketId, ex);
            }
            return null;
        });
    }

    private Optional<DocumentSeriesInfo> findByIdInternal(String seriesId) throws BasicException {
        String sql = "SELECT " + SELECT_COLUMNS + " FROM doc_series WHERE id = ?";
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setString(1, seriesId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new BasicException("Failed to find document series: " + seriesId, ex);
        }
    }

    private Optional<DocumentSeriesInfo> findByIdForUpdate(String seriesId) throws BasicException {
        String sql = "SELECT " + SELECT_COLUMNS + " FROM doc_series WHERE id = ?"
                + (supportsForUpdate() ? " FOR UPDATE" : "");
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setString(1, seriesId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new BasicException("Failed to lock document series for update: " + seriesId, ex);
        }
    }

    private boolean supportsForUpdate() {
        try {
            String product = connection().getMetaData().getDatabaseProductName();
            return product == null || !product.toLowerCase().contains("sqlite");
        } catch (SQLException ex) {
            return true;
        }
    }

    private boolean existsByScopeAndCode(
            String companyId,
            String storeId,
            String terminalId,
            String docType,
            String code
    ) throws BasicException {
        String sql = "SELECT 1 FROM doc_series "
                + "WHERE company_id = ? AND store_id = ? AND terminal_id = ? AND doc_type = ? AND code = ?";
        try (PreparedStatement ps = connection().prepareStatement(sql)) {
            ps.setString(1, companyId);
            ps.setString(2, storeId);
            ps.setString(3, terminalId);
            ps.setString(4, docType);
            ps.setString(5, code);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            throw new BasicException("Failed to check document series uniqueness", ex);
        }
    }

    private static int specificityScore(DocumentSeriesInfo series, AllocateDocumentNumberCommand cmd) {
        boolean storeExact = !DocumentSeriesInfo.ALL_STORES.equals(series.storeId())
                && series.storeId().equals(cmd.storeId());
        boolean terminalExact = !DocumentSeriesInfo.ALL_TERMINALS.equals(series.terminalId())
                && series.terminalId().equals(cmd.terminalId());
        if (storeExact && terminalExact) {
            return 3;
        }
        if (storeExact) {
            return 2;
        }
        return 1;
    }

    private static void assertNoStructuralMutation(DocumentSeriesInfo existing, UpdateDocumentSeriesCommand cmd)
            throws DocumentSeriesException {
        if ((cmd.prefixTemplate() != null && !Objects.equals(cmd.prefixTemplate(), existing.prefixTemplate()))
                || (cmd.suffixTemplate() != null && !Objects.equals(cmd.suffixTemplate(), existing.suffixTemplate()))
                || (cmd.separatorChar() != null && !Objects.equals(cmd.separatorChar(), existing.separatorChar()))
                || (cmd.paddingDigits() != null && cmd.paddingDigits() != existing.paddingDigits())
                || (cmd.startNumber() != null && cmd.startNumber() != existing.startNumber())
                || (cmd.incrementBy() != null && cmd.incrementBy() != existing.incrementBy())
                || (cmd.resetPolicy() != null && cmd.resetPolicy() != existing.resetPolicy())) {
            throw new DocumentSeriesException(
                    DocumentSeriesException.ErrorCode.IMMUTABLE_USED_SERIES,
                    "Structural fields of used document series '" + existing.code()
                            + "' cannot be modified (current_index=" + existing.currentIndex() + ")");
        }
    }

    private <T> T inTransaction(TransactionalWork<T> work) throws BasicException {
        if (session == null) {
            throw new IllegalStateException("DataLogicDocumentSeries has not been initialized with a Session");
        }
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

    private Connection connection() throws SQLException {
        if (session == null) {
            throw new IllegalStateException("DataLogicDocumentSeries has not been initialized with a Session");
        }
        return session.getConnection();
    }

    private static List<DocumentSeriesInfo> readAll(ResultSet rs) throws SQLException {
        List<DocumentSeriesInfo> list = new ArrayList<>();
        while (rs.next()) {
            list.add(mapRow(rs));
        }
        return List.copyOf(list);
    }

    private static DocumentSeriesInfo mapRow(ResultSet rs) throws SQLException {
        long endNumVal = rs.getLong("end_number");
        Long endNumber = rs.wasNull() ? null : endNumVal;
        return new DocumentSeriesInfo(
                rs.getString("id"),
                rs.getString("company_id"),
                rs.getString("store_id"),
                rs.getString("terminal_id"),
                rs.getString("locale_code"),
                rs.getString("doc_type"),
                rs.getString("code"),
                rs.getString("name"),
                rs.getString("prefix_template"),
                rs.getString("suffix_template"),
                rs.getString("separator_char"),
                rs.getInt("padding_digits"),
                rs.getLong("start_number"),
                endNumber,
                rs.getLong("current_index"),
                rs.getInt("increment_by"),
                ResetPolicy.fromCode(rs.getString("reset_policy")),
                readInstant(rs, "last_reset_date"),
                rs.getString("fiscal_certification_code"),
                RegistrationStatus.fromCode(rs.getString("registration_status")),
                readInstant(rs, "registered_at"),
                rs.getBoolean("is_gapless_mandatory"),
                rs.getBoolean("requires_crypto_hash"),
                readInstant(rs, "start_date"),
                readInstant(rs, "end_date"),
                rs.getBoolean("active"),
                readInstant(rs, "created_at"),
                readInstant(rs, "updated_at")
        );
    }

    private static Instant readInstant(ResultSet rs, String column) throws SQLException {
        try {
            Timestamp ts = rs.getTimestamp(column);
            return ts == null ? null : ts.toInstant();
        } catch (SQLException ex) {
            Object raw = rs.getObject(column);
            if (raw == null) {
                return null;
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
    }

    private static void setNullableString(PreparedStatement ps, int idx, String val) throws SQLException {
        if (val == null) {
            ps.setNull(idx, Types.VARCHAR);
        } else {
            ps.setString(idx, val);
        }
    }

    private static void setNullableLong(PreparedStatement ps, int idx, Long val) throws SQLException {
        if (val == null) {
            ps.setNull(idx, Types.BIGINT);
        } else {
            ps.setLong(idx, val);
        }
    }

    private static void setNullableTimestamp(PreparedStatement ps, int idx, Instant val) throws SQLException {
        if (val == null) {
            ps.setNull(idx, Types.TIMESTAMP);
        } else {
            ps.setTimestamp(idx, Timestamp.from(val));
        }
    }

    @FunctionalInterface
    private interface TransactionalWork<T> {
        T run() throws BasicException;
    }
}
