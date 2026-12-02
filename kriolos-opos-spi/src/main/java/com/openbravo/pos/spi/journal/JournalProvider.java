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

/**
 * Service Provider Interface (SPI) discovered via {@link java.util.ServiceLoader} to supply a
 * concrete {@link JournalService} implementation (e.g. JDBC {@code pos_journal}, JSONL file, Kafka).
 * <p>
 * Omitting all {@code JournalProvider} implementations from the deployment cleanly disables
 * journaling with zero code changes.
 */
public interface JournalProvider {

    /**
     * Unique provider identifier (e.g. {@code "jdbc"}, {@code "jsonl"}, {@code "kafka"}).
     */
    String providerId();

    /**
     * Selection priority when multiple providers are available (lower value wins).
     */
    default int priority() {
        return 100;
    }

    /**
     * Creates a {@link JournalService} instance for the supplied {@code context},
     * or returns {@link NoOpJournalService#INSTANCE} if prerequisites (such as a DB session) are absent.
     */
    JournalService create(JournalContext context);
}
