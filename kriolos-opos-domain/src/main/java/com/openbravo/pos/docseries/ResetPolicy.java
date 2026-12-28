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
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Objects;

/**
 * Periodic sequence reset policy for a {@link DocumentSeriesInfo}.
 */
public enum ResetPolicy {
    NEVER,
    DAILY,
    MONTHLY,
    YEARLY;

    /**
     * Evaluates whether the sequence counter must reset to {@code start_number}
     * at {@code now} relative to {@code lastResetDate} in the given {@code zone}.
     */
    public boolean shouldReset(Instant lastResetDate, Instant now, ZoneId zone) {
        Objects.requireNonNull(now, "now must not be null");
        Objects.requireNonNull(zone, "zone must not be null");
        if (this == NEVER || lastResetDate == null) {
            return false;
        }
        LocalDate last = lastResetDate.atZone(zone).toLocalDate();
        LocalDate current = now.atZone(zone).toLocalDate();
        return switch (this) {
            case NEVER -> false;
            case DAILY -> current.isAfter(last);
            case MONTHLY -> YearMonth.from(current).isAfter(YearMonth.from(last));
            case YEARLY -> current.getYear() > last.getYear();
        };
    }

    public static ResetPolicy fromCode(String value) {
        if (value == null || value.isBlank()) {
            return NEVER;
        }
        return ResetPolicy.valueOf(value.trim().toUpperCase());
    }
}
