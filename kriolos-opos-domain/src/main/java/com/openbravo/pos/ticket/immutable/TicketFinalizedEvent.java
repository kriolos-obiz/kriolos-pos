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
package com.openbravo.pos.ticket.immutable;

import java.time.Instant;
import java.util.Objects;

/**
 * Immutable domain event emitted when a ticket is finalized and sealed.
 * Provides the forward-compatible integration contract for the Audit Journal (#86).
 */
public record TicketFinalizedEvent(
        String ticketId,
        String docSeriesId,
        String docNumber,
        Instant finalizedAt,
        String primaryHash,
        TicketSnapshot snapshot
) {
    public TicketFinalizedEvent {
        Objects.requireNonNull(ticketId, "ticketId must not be null");
        Objects.requireNonNull(finalizedAt, "finalizedAt must not be null");
        Objects.requireNonNull(primaryHash, "primaryHash must not be null");
        Objects.requireNonNull(snapshot, "snapshot must not be null");
    }
}
