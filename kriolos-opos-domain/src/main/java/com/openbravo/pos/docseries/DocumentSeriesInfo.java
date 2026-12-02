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
import java.util.OptionalLong;

/**
 * Immutable snapshot of a {@code doc_series} configuration and its current sequence state.
 */
public record DocumentSeriesInfo(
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
        long currentIndex,
        int incrementBy,
        ResetPolicy resetPolicy,
        Instant lastResetDate,
        String fiscalCertificationCode,
        RegistrationStatus registrationStatus,
        Instant registeredAt,
        boolean gaplessMandatory,
        boolean requiresCryptoHash,
        Instant startDate,
        Instant endDate,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {

    public static final String DEFAULT_COMPANY = "DEFAULT";
    public static final String ALL_STORES = "ALL";
    public static final String ALL_TERMINALS = "ALL";
    public static final String DEFAULT_LOCALE = "default";

    public DocumentSeriesInfo {
        Objects.requireNonNull(id, "id must not be null");
        companyId = normalizeOrDefault(companyId, DEFAULT_COMPANY);
        storeId = normalizeOrDefault(storeId, ALL_STORES);
        terminalId = normalizeOrDefault(terminalId, ALL_TERMINALS);
        localeCode = normalizeOrDefault(localeCode, DEFAULT_LOCALE);
        if (docType == null || docType.isBlank()) {
            throw new IllegalArgumentException("docType must not be blank");
        }
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("code must not be blank");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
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

    /**
     * Returns {@code true} if at least one document number has already been issued from this series.
     * Used series are structurally immutable (cannot change template, code, scope, or be deleted).
     */
    public boolean isUsed() {
        return currentIndex > 0;
    }

    /**
     * Returns remaining allocatable numbers when {@code endNumber} is bounded, or empty if unbounded.
     */
    public OptionalLong remainingCapacity() {
        if (endNumber == null) {
            return OptionalLong.empty();
        }
        long next = currentIndex == 0 ? startNumber : currentIndex + incrementBy;
        if (next > endNumber) {
            return OptionalLong.of(0L);
        }
        return OptionalLong.of(((endNumber - next) / incrementBy) + 1L);
    }

    /**
     * Returns {@code true} if {@code timestamp} falls within the optional {@code [startDate, endDate]} window.
     */
    public boolean isWithinValidityWindow(Instant timestamp) {
        Objects.requireNonNull(timestamp, "timestamp must not be null");
        if (startDate != null && timestamp.isBefore(startDate)) {
            return false;
        }
        return endDate == null || !timestamp.isAfter(endDate);
    }

    /**
     * Returns {@code true} if the series is active, fiscally issuable, and valid at {@code timestamp}.
     */
    public boolean isIssuable(Instant timestamp) {
        return active
                && registrationStatus.isIssuable()
                && isWithinValidityWindow(timestamp);
    }

    private static String normalizeOrDefault(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value.trim();
    }
}
