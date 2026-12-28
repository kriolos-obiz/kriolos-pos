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

import java.time.Instant;
import java.util.Objects;

/**
 * Immutable reference linking a finalized ticket (e.g. paid invoice or credit note)
 * to an originating document (e.g. Ticket Preview / Consulta de Mesa, Proforma, or parent Invoice).
 */
public record TicketReference(
        String id,
        String ticketId,
        String refTicketId,
        String refDocType,
        String refDocNumber,
        Instant refDocDate,
        TicketReferenceRelation relationType,
        Instant createdAt
) {
    public TicketReference {
        Objects.requireNonNull(id, "id must not be null");
        if (ticketId == null || ticketId.isBlank()) {
            throw new IllegalArgumentException("ticketId must not be blank");
        }
        if (refDocType == null || refDocType.isBlank()) {
            throw new IllegalArgumentException("refDocType must not be blank");
        }
        if (refDocNumber == null || refDocNumber.isBlank()) {
            throw new IllegalArgumentException("refDocNumber must not be blank");
        }
        relationType = relationType == null ? TicketReferenceRelation.ORIGINATING_DOC : relationType;
        createdAt = createdAt == null ? Instant.now() : createdAt;
    }
}
