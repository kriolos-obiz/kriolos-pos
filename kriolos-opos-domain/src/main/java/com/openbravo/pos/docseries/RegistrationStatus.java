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
 * Fiscal authority registration lifecycle status for a {@link DocumentSeriesInfo}.
 * <p>
 * Used by jurisdictions requiring prior series registration via government web service
 * or portal (e.g. Portugal AT ATCUD {@code SeriesWS}, Cabo Verde DNRE e-Fatura / LED).
 */
public enum RegistrationStatus {
    NOT_REQUIRED,
    PENDING_REGISTRATION,
    REGISTERED,
    FAILED,
    CANCELLED;

    /**
     * Returns {@code true} only when this status allows issuing documents from the series.
     */
    public boolean isIssuable() {
        return this == NOT_REQUIRED || this == REGISTERED;
    }

    public static RegistrationStatus fromCode(String value) {
        if (value == null || value.isBlank()) {
            return NOT_REQUIRED;
        }
        return RegistrationStatus.valueOf(value.trim().toUpperCase());
    }
}
