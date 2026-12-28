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
import java.util.Objects;

/**
 * Immutable append-only Audit Journal entry.
 */
public record JournalEntry(
        String eventId,
        String eventType,
        Instant occurredAt,
        String userId,
        String terminalId,
        String storeId,
        String entityId,
        String payloadJson,
        String prevHash,
        String entryHash
) {
    public static final String DEFAULT_STORE = "DEFAULT";
    public static final String GENESIS_HASH = "GENESIS";

    public JournalEntry {
        Objects.requireNonNull(eventId, "eventId must not be null");
        if (eventType == null || eventType.isBlank()) {
            throw new IllegalArgumentException("eventType must not be blank");
        }
        occurredAt = occurredAt == null ? Instant.now() : occurredAt;
        userId = (userId == null || userId.isBlank()) ? "SYSTEM" : userId.trim();
        terminalId = (terminalId == null || terminalId.isBlank()) ? "UNKNOWN" : terminalId.trim();
        storeId = (storeId == null || storeId.isBlank()) ? DEFAULT_STORE : storeId.trim();
        payloadJson = (payloadJson == null || payloadJson.isBlank()) ? "{}" : payloadJson;
    }
}
