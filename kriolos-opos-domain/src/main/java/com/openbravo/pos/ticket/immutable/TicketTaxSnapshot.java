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

import com.openbravo.format.Formats;
import java.math.BigDecimal;
import java.util.Objects;

/**
 * Immutable per-tax summary persisted in {@code tickettaxes} v5.1.0.
 * Answers for each tax used on the ticket: what rate was applied ({@code taxRate}),
 * how many lines it applied to ({@code lineCount}), how much taxable amount it applied to
 * ({@code base}), how much tax was collected ({@code amount}), and the gross total ({@code total}).
 */
public record TicketTaxSnapshot(
        String id,
        String ticketId,
        String taxId,
        String taxName,
        String taxCategoryId,
        String taxCategoryName,
        BigDecimal taxRate,
        boolean rateCascade,
        Integer rateOrder,
        int lineCount,
        BigDecimal base,
        BigDecimal amount,
        BigDecimal total
) {
    public TicketTaxSnapshot {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(ticketId, "ticketId must not be null");
        Objects.requireNonNull(taxId, "taxId must not be null");
        Objects.requireNonNull(taxName, "taxName must not be null");
        Objects.requireNonNull(taxRate, "taxRate must not be null");
        if (lineCount < 0) {
            throw new IllegalArgumentException("lineCount must be >= 0");
        }
        Objects.requireNonNull(base, "base must not be null");
        Objects.requireNonNull(amount, "amount must not be null");
        Objects.requireNonNull(total, "total must not be null");
    }

    /**
     * Returns the immutable tax display name (JavaBean alias for Velocity templates).
     */
    public String getTaxName() {
        return taxName;
    }

    /**
     * Formats the immutable tax display name without recalculation.
     */
    public String printTaxName() {
        return Formats.STRING.formatValue(taxName);
    }

    /**
     * Formats the immutable tax rate percentage without recalculation.
     */
    public String printTaxRate() {
        return Formats.PERCENT.formatValue(taxRate.doubleValue());
    }

    /**
     * Formats the immutable taxable base amount without recalculation.
     */
    public String printBase() {
        return Formats.CURRENCY.formatValue(base.doubleValue());
    }

    /**
     * Alias of {@link #printBase()} for backward compatibility with existing Velocity templates.
     */
    public String printSubTotal() {
        return printBase();
    }

    /**
     * Formats the immutable tax amount without recalculation.
     */
    public String printAmount() {
        return Formats.CURRENCY.formatValue(amount.doubleValue());
    }

    /**
     * Alias of {@link #printAmount()} for backward compatibility with existing Velocity templates.
     */
    public String printTax() {
        return printAmount();
    }

    /**
     * Formats the immutable gross total ({@code base + amount}) without recalculation.
     */
    public String printTotal() {
        return Formats.CURRENCY.formatValue(total.doubleValue());
    }
}
