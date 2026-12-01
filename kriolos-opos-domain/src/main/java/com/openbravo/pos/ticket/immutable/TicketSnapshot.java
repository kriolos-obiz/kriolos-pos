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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Canonical Write-Once-Read-Many (WORM) aggregate snapshot of a finalized POS ticket.
 * Serves as the deterministic input for cryptographic sealing ({@code ticketsecurity})
 * and for {@link TicketFinalizedEvent} audit journal integration (#86).
 */
public record TicketSnapshot(
        String id,
        int ticketType,
        int ticketId,
        int status,
        String money,
        Instant dateNew,
        String host,
        String personId,
        String personName,
        BigDecimal subtotal,
        BigDecimal taxTotal,
        BigDecimal discountTotal,
        BigDecimal total,
        BigDecimal articlesCount,
        String currencyCode,
        String docSeriesId,
        String docType,
        String docNumber,
        String parentTicketId,
        Instant finalizedAt,
        TicketCustomerSnapshot customer,
        List<TicketLineSnapshot> lines,
        List<TicketTaxSnapshot> taxes
) {
    public TicketSnapshot {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(subtotal, "subtotal must not be null");
        Objects.requireNonNull(taxTotal, "taxTotal must not be null");
        Objects.requireNonNull(discountTotal, "discountTotal must not be null");
        Objects.requireNonNull(total, "total must not be null");
        Objects.requireNonNull(articlesCount, "articlesCount must not be null");
        lines = lines == null ? List.of() : List.copyOf(lines);
        taxes = taxes == null ? List.of() : List.copyOf(taxes);
    }
}
