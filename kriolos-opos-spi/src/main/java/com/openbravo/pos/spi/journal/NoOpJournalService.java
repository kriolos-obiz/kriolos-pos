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
 * Zero-overhead Null-Object implementation of {@link JournalService} used when
 * journaling is disabled or no {@link JournalProvider} is installed.
 */
public enum NoOpJournalService implements JournalService {
    INSTANCE;

    @Override
    public boolean isEnabled() {
        return false;
    }

    @Override
    public JournalEntry record(RecordJournalEventCommand command) {
        return new JournalEntry(
                command.eventId(),
                command.eventType(),
                command.occurredAt(),
                command.userId(),
                command.terminalId(),
                command.storeId(),
                command.entityId(),
                command.payloadJson(),
                JournalEntry.GENESIS_HASH,
                "NOOP"
        );
    }

    @Override
    public void recordAsync(RecordJournalEventCommand command) {
        // Intentional no-op: zero allocations, zero threads, zero I/O
    }

    @Override
    public List<JournalEntry> queryEvents(JournalQuery query) {
        return List.of();
    }

    @Override
    public JournalChainVerificationResult verifyChain() {
        return JournalChainVerificationResult.ok(0L);
    }
}
