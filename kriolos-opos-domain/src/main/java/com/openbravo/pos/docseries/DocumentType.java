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

import java.util.Arrays;
import java.util.Optional;

/**
 * Standard commercial, operational, inventory, and treasury document types
 * supported by the Document Number Series engine (GitHub Issue #87).
 */
public enum DocumentType {

    // Sales & Billing
    SALE_INVOICE("sale.invoice", "FT"),
    SALE_SIMPLIFIED("sale.simplified", "FS"),
    SALE_INVOICE_RECEIPT("sale.invoice_receipt", "FR"),
    SALE_CREDIT_NOTE("sale.credit_note", "NC"),
    SALE_DEBIT_NOTE("sale.debit_note", "ND"),

    // Order & Operations
    SALE_PROFORMA("sale.proforma", "FP"),
    SALE_TICKET_PREVIEW("sale.ticket_preview", "TP"),
    SALE_PICKUP("sale.pickup", "TK"),
    SALE_TABLE_ORDER("sale.table_order", "PED"),
    SALE_DELIVERY_NOTE("sale.delivery_note", "GD"),

    // Inventory & Logistics
    INVENTORY_GOODS_RECEIPT("inventory.goods_receipt", "GR"),
    INVENTORY_GOODS_ISSUE("inventory.goods_issue", "GI"),
    INVENTORY_TRANSFER("inventory.transfer", "GT"),
    INVENTORY_COUNT("inventory.count", "INV"),

    // Treasury & Finance
    TREASURY_RECEIPT("treasury.receipt", "RC"),
    TREASURY_VOUCHER("treasury.voucher", "VCH"),
    TREASURY_Z_CLOSURE("treasury.z_closure", "Z");

    private final String code;
    private final String defaultAcronym;

    DocumentType(String code, String defaultAcronym) {
        this.code = code;
        this.defaultAcronym = defaultAcronym;
    }

    /**
     * Canonical database/API identifier (e.g. {@code "sale.invoice"}).
     */
    public String code() {
        return code;
    }

    /**
     * Default short document acronym used for {@code {DOC_CODE}} placeholder expansion (e.g. {@code "FT"}).
     */
    public String defaultAcronym() {
        return defaultAcronym;
    }

    public static Optional<DocumentType> fromCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        String normalized = code.trim();
        return Arrays.stream(values())
                .filter(type -> type.code.equalsIgnoreCase(normalized))
                .findFirst();
    }

    /**
     * Resolves the default {@code {DOC_CODE}} acronym for either a standard or custom {@code doc_type}.
     */
    public static String resolveAcronym(String docTypeCode) {
        return fromCode(docTypeCode)
                .map(DocumentType::defaultAcronym)
                .orElseGet(() -> {
                    if (docTypeCode == null || docTypeCode.isBlank()) {
                        return "DOC";
                    }
                    String trimmed = docTypeCode.trim();
                    int dot = trimmed.lastIndexOf('.');
                    String tail = dot >= 0 && dot + 1 < trimmed.length() ? trimmed.substring(dot + 1) : trimmed;
                    return tail.toUpperCase();
                });
    }
}
