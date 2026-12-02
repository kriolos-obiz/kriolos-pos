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
import java.time.ZoneId;

/**
 * Command to allocate (or preview) the next document number for a given document type and scope.
 */
public record AllocateDocumentNumberCommand(
        String docType,
        String companyId,
        String storeId,
        String terminalId,
        Instant timestamp,
        ZoneId zoneId
) {
    public AllocateDocumentNumberCommand {
        if (docType == null || docType.isBlank()) {
            throw new IllegalArgumentException("docType must not be blank");
        }
        docType = docType.trim();
        companyId = normalize(companyId, DocumentSeriesInfo.DEFAULT_COMPANY);
        storeId = normalize(storeId, DocumentSeriesInfo.ALL_STORES);
        terminalId = normalize(terminalId, DocumentSeriesInfo.ALL_TERMINALS);
        timestamp = timestamp == null ? Instant.now() : timestamp;
        zoneId = zoneId == null ? ZoneId.systemDefault() : zoneId;
    }

    public static AllocateDocumentNumberCommand of(DocumentType type) {
        return new AllocateDocumentNumberCommand(
                type.code(),
                DocumentSeriesInfo.DEFAULT_COMPANY,
                DocumentSeriesInfo.ALL_STORES,
                DocumentSeriesInfo.ALL_TERMINALS,
                Instant.now(),
                ZoneId.systemDefault());
    }

    public static AllocateDocumentNumberCommand of(DocumentType type, String storeId, String terminalId) {
        return new AllocateDocumentNumberCommand(
                type.code(),
                DocumentSeriesInfo.DEFAULT_COMPANY,
                storeId,
                terminalId,
                Instant.now(),
                ZoneId.systemDefault());
    }

    private static String normalize(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value.trim();
    }
}
