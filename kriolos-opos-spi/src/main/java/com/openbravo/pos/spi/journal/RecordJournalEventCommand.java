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

import java.time.Instant;
import java.util.UUID;

/**
 * Immutable Command Pattern record for appending an event to the {@link JournalService}.
 */
public record RecordJournalEventCommand(
        String eventId,
        String eventType,
        Instant occurredAt,
        String userId,
        String terminalId,
        String storeId,
        String entityId,
        String payloadJson
) {
    public RecordJournalEventCommand {
        eventId = (eventId == null || eventId.isBlank()) ? UUID.randomUUID().toString() : eventId.trim();
        if (eventType == null || eventType.isBlank()) {
            throw new IllegalArgumentException("eventType must not be blank");
        }
        eventType = eventType.trim();
        occurredAt = occurredAt == null ? Instant.now() : occurredAt;
        userId = (userId == null || userId.isBlank()) ? "SYSTEM" : userId.trim();
        terminalId = (terminalId == null || terminalId.isBlank()) ? "UNKNOWN" : terminalId.trim();
        storeId = (storeId == null || storeId.isBlank()) ? JournalEntry.DEFAULT_STORE : storeId.trim();
        payloadJson = (payloadJson == null || payloadJson.isBlank()) ? "{}" : payloadJson;
    }

    public static RecordJournalEventCommand of(
            JournalEventType type,
            String userId,
            String terminalId,
            String storeId,
            String entityId,
            String payloadJson
    ) {
        return new RecordJournalEventCommand(
                null, type.code(), Instant.now(), userId, terminalId, storeId, entityId, payloadJson);
    }
}
