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
import java.util.Objects;

/**
 * Immutable result of allocating (or previewing) a formatted document number from a {@link DocumentSeriesInfo}.
 */
public record IssuedDocumentNumber(
        String seriesId,
        String docType,
        String seriesCode,
        long sequenceNumber,
        String formattedNumber,
        String fiscalCertificationCode,
        boolean requiresCryptoHash,
        Instant issuedAt,
        boolean wasReset
) {
    public IssuedDocumentNumber {
        Objects.requireNonNull(seriesId, "seriesId must not be null");
        Objects.requireNonNull(docType, "docType must not be null");
        Objects.requireNonNull(seriesCode, "seriesCode must not be null");
        Objects.requireNonNull(formattedNumber, "formattedNumber must not be null");
        Objects.requireNonNull(issuedAt, "issuedAt must not be null");
    }
}
