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

/**
 * Semantic relationship between a ticket and a referenced document in {@code ticket_references}.
 */
public enum TicketReferenceRelation {
    /**
     * Originating pre-invoice working document (e.g. Ticket Preview / Consulta de Mesa, Proforma).
     */
    ORIGINATING_DOC,
    /**
     * Invoice being credited by a Credit Note ({@code sale.credit_note}).
     */
    CREDIT_FOR,
    /**
     * Invoice being adjusted by a Debit Note ({@code sale.debit_note}).
     */
    DEBIT_FOR,
    /**
     * Parent order or preview from which a split bill was derived.
     */
    SPLIT_FROM;

    public static TicketReferenceRelation fromCode(String value) {
        if (value == null || value.isBlank()) {
            return ORIGINATING_DOC;
        }
        return TicketReferenceRelation.valueOf(value.trim().toUpperCase());
    }
}
