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
import java.util.Objects;

/**
 * Immutable snapshot of a single ticket line at checkout time (maps to {@code ticketlines} v5.1.0).
 * Captures frozen product, cost, category, tax rule, and line calculation values so historical
 * tickets and reports remain invariant under master-data edits.
 */
public record TicketLineSnapshot(
        String ticketId,
        int lineNumber,
        String productId,
        String attributeSetInstanceId,
        String productReference,
        String productCode,
        String productName,
        String productCategoryId,
        String productCategoryName,
        BigDecimal productPriceBuy,
        boolean productIsService,
        BigDecimal units,
        BigDecimal unitPrice,
        String taxId,
        String taxName,
        String taxCategoryId,
        String taxCategoryName,
        BigDecimal taxRate,
        boolean taxRateCascade,
        Integer taxRateOrder,
        BigDecimal lineSubtotal,
        BigDecimal lineTax,
        BigDecimal lineTotal
) {
    public TicketLineSnapshot {
        Objects.requireNonNull(ticketId, "ticketId must not be null");
        if (lineNumber < 0) {
            throw new IllegalArgumentException("lineNumber must be >= 0");
        }
        Objects.requireNonNull(units, "units must not be null");
        Objects.requireNonNull(unitPrice, "unitPrice must not be null");
        Objects.requireNonNull(taxRate, "taxRate must not be null");
        Objects.requireNonNull(lineSubtotal, "lineSubtotal must not be null");
        Objects.requireNonNull(lineTax, "lineTax must not be null");
        Objects.requireNonNull(lineTotal, "lineTotal must not be null");
    }
}
