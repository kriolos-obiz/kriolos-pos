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

/**
 * Command to update an existing Document Number Series.
 * <p>
 * Once a series has been used ({@code current_index > 0}), structural fields
 * ({@code prefixTemplate}, {@code suffixTemplate}, {@code separatorChar}, {@code paddingDigits},
 * {@code startNumber}, {@code incrementBy}, {@code resetPolicy}) are locked against mutation;
 * only {@code name}, {@code endNumber} (monotonic upward extension), {@code endDate}, and {@code active}
 * may be updated.
 */
public record UpdateDocumentSeriesCommand(
        String seriesId,
        String name,
        String prefixTemplate,
        String suffixTemplate,
        String separatorChar,
        Integer paddingDigits,
        Long startNumber,
        Long endNumber,
        Integer incrementBy,
        ResetPolicy resetPolicy,
        Instant startDate,
        Instant endDate,
        Boolean active
) {
    public UpdateDocumentSeriesCommand {
        if (seriesId == null || seriesId.isBlank()) {
            throw new IllegalArgumentException("seriesId must not be blank");
        }
        seriesId = seriesId.trim();
        if (name != null && name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank when provided");
        }
        if (paddingDigits != null && (paddingDigits < 0 || paddingDigits > 18)) {
            throw new IllegalArgumentException("paddingDigits must be between 0 and 18");
        }
        if (startNumber != null && startNumber < 0) {
            throw new IllegalArgumentException("startNumber must be >= 0");
        }
        if (incrementBy != null && incrementBy <= 0) {
            throw new IllegalArgumentException("incrementBy must be > 0");
        }
    }
}
