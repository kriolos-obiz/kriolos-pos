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
import java.util.UUID;

/**
 * Command to create a new Document Number Series.
 */
public record CreateDocumentSeriesCommand(
        String id,
        String companyId,
        String storeId,
        String terminalId,
        String localeCode,
        String docType,
        String code,
        String name,
        String prefixTemplate,
        String suffixTemplate,
        String separatorChar,
        int paddingDigits,
        long startNumber,
        Long endNumber,
        int incrementBy,
        ResetPolicy resetPolicy,
        String fiscalCertificationCode,
        RegistrationStatus registrationStatus,
        boolean gaplessMandatory,
        boolean requiresCryptoHash,
        Instant startDate,
        Instant endDate,
        boolean active
) {
    public CreateDocumentSeriesCommand {
        id = (id == null || id.isBlank()) ? UUID.randomUUID().toString() : id.trim();
        companyId = normalize(companyId, DocumentSeriesInfo.DEFAULT_COMPANY);
        storeId = normalize(storeId, DocumentSeriesInfo.ALL_STORES);
        terminalId = normalize(terminalId, DocumentSeriesInfo.ALL_TERMINALS);
        localeCode = normalize(localeCode, DocumentSeriesInfo.DEFAULT_LOCALE);
        if (docType == null || docType.isBlank()) {
            throw new IllegalArgumentException("docType must not be blank");
        }
        docType = docType.trim();
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("code must not be blank");
        }
        code = code.trim();
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        name = name.trim();
        separatorChar = separatorChar == null ? "/" : separatorChar;
        if (paddingDigits < 0 || paddingDigits > 18) {
            throw new IllegalArgumentException("paddingDigits must be between 0 and 18");
        }
        if (startNumber < 0) {
            throw new IllegalArgumentException("startNumber must be >= 0");
        }
        if (endNumber != null && endNumber < startNumber) {
            throw new IllegalArgumentException("endNumber must be >= startNumber");
        }
        if (incrementBy <= 0) {
            throw new IllegalArgumentException("incrementBy must be > 0");
        }
        resetPolicy = resetPolicy == null ? ResetPolicy.NEVER : resetPolicy;
        registrationStatus = registrationStatus == null ? RegistrationStatus.NOT_REQUIRED : registrationStatus;
    }

    private static String normalize(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value.trim();
    }
}
