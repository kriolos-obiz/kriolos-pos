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
package com.openbravo.pos.spi.journal;

import java.util.List;

/**
 * Append-only Audit Journal service contract (GitHub Issue #86).
 * <p>
 * Completely optional: when no {@link JournalProvider} is present on the classpath or when
 * journaling is disabled in configuration, {@link JournalServiceRegistry} returns
 * {@link NoOpJournalService#INSTANCE} ({@link #isEnabled()} == {@code false}) with zero
 * runtime, thread, or database overhead.
 */
public interface JournalService extends AutoCloseable {

    /**
     * Returns {@code true} when an active journal implementation is recording events,
     * or {@code false} for {@link NoOpJournalService}.
     */
    boolean isEnabled();

    /**
     * Synchronously appends an event (participating in the caller's active transaction when supported).
     */
    JournalEntry record(RecordJournalEventCommand command);

    /**
     * Enqueues an observational event for non-blocking asynchronous persistence.
     */
    default void recordAsync(RecordJournalEventCommand command) {
        record(command);
    }

    /**
     * Queries recorded journal entries matching {@code query}.
     */
    List<JournalEntry> queryEvents(JournalQuery query);

    /**
     * Verifies the cryptographic SHA-256 hash chain across stored entries.
     */
    JournalChainVerificationResult verifyChain();

    /**
     * Flushes any buffered asynchronous events to the underlying sink.
     */
    default void flush() {
    }

    @Override
    default void close() {
        flush();
    }
}
