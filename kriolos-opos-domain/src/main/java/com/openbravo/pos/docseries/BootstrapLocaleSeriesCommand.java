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

import java.time.Year;

/**
 * Command to bootstrap the standard set of document series for a locale
 * (e.g. {@code pt-PT}, {@code pt-CV}, {@code default}).
 */
public record BootstrapLocaleSeriesCommand(
        String localeCode,
        String companyId,
        String storeId,
        String terminalId,
        int fiscalYear
) {
    public BootstrapLocaleSeriesCommand {
        localeCode = (localeCode == null || localeCode.isBlank())
                ? DocumentSeriesInfo.DEFAULT_LOCALE
                : localeCode.trim();
        companyId = normalize(companyId, DocumentSeriesInfo.DEFAULT_COMPANY);
        storeId = normalize(storeId, DocumentSeriesInfo.ALL_STORES);
        terminalId = normalize(terminalId, DocumentSeriesInfo.ALL_TERMINALS);
        if (fiscalYear < 2000 || fiscalYear > 9999) {
            throw new IllegalArgumentException("fiscalYear must be a 4-digit year >= 2000");
        }
    }

    public static BootstrapLocaleSeriesCommand forCurrentYear(String localeCode) {
        return new BootstrapLocaleSeriesCommand(
                localeCode,
                DocumentSeriesInfo.DEFAULT_COMPANY,
                DocumentSeriesInfo.ALL_STORES,
                DocumentSeriesInfo.ALL_TERMINALS,
                Year.now().getValue());
    }

    private static String normalize(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value.trim();
    }
}
