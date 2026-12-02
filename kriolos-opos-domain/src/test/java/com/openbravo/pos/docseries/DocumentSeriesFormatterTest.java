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
import java.time.ZoneOffset;
import java.util.OptionalLong;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("DocumentSeriesFormatter & ResetPolicy Unit Tests (KP-224)")
class DocumentSeriesFormatterTest {

    private static final Instant T_2026_12_01 = Instant.parse("2026-12-01T14:30:00Z");

    @ParameterizedTest(name = "prefix={0}, suffix={1}, pad={2}, seq={3} -> {4}")
    @CsvSource({
            "'{DOC_CODE}/{YEAR}/', '', 6, 42, 'FT/2026/000042'",
            "'CM {CODE}{SEP}', '', 5, 7, 'CM 2026A/00007'",
            "'{STORE_CODE}-{TERMINAL_CODE}-{YY}{MONTH}{DAY}-', '-PT', 4, 15, 'S01-POS02-261201-0015-PT'",
            "'', '', 0, 99, 'FT 2026A/99'"
    })
    void formatsTemplatesWithPlaceholdersAndPadding(
            String prefix,
            String suffix,
            int padding,
            long seq,
            String expected
    ) {
        DocumentSeriesInfo series = baseSeries(
                DocumentType.SALE_INVOICE.code(),
                prefix.isEmpty() ? null : prefix,
                suffix.isEmpty() ? null : suffix,
                padding,
                1L,
                null,
                0L,
                ResetPolicy.NEVER,
                null,
                RegistrationStatus.NOT_REQUIRED,
                true
        );

        String formatted = DocumentSeriesFormatter.formatNumber(series, seq, T_2026_12_01, ZoneOffset.UTC);
        assertEquals(expected, formatted);
    }

    @ParameterizedTest(name = "policy={0}, last={1}, now={2} -> shouldReset={3}")
    @CsvSource({
            "NEVER,   2025-12-31T23:59:59Z, 2026-01-01T00:00:01Z, false",
            "DAILY,   2026-12-01T08:00:00Z, 2026-12-01T23:59:00Z, false",
            "DAILY,   2026-12-01T23:59:00Z, 2026-12-02T00:01:00Z, true",
            "MONTHLY, 2026-11-30T23:59:00Z, 2026-12-01T00:01:00Z, true",
            "MONTHLY, 2026-12-01T00:01:00Z, 2026-12-31T23:59:00Z, false",
            "YEARLY,  2025-12-31T23:59:00Z, 2026-01-01T00:00:01Z, true",
            "YEARLY,  2026-01-01T00:00:01Z, 2026-12-31T23:59:00Z, false"
    })
    void evaluatesResetPolicyBoundaries(
            ResetPolicy policy,
            String lastIso,
            String nowIso,
            boolean expectedReset
    ) {
        assertEquals(
                expectedReset,
                policy.shouldReset(Instant.parse(lastIso), Instant.parse(nowIso), ZoneOffset.UTC));
    }

    @Test
    @DisplayName("Rejects inactive, unregistered, outside-window, and exhausted series with typed error codes")
    void enforcesGuardsAndCapacity() {
        DocumentSeriesInfo inactive = baseSeries(
                DocumentType.SALE_INVOICE.code(), "FT/{YEAR}/", null, 6, 1L, null, 0L,
                ResetPolicy.NEVER, null, RegistrationStatus.NOT_REQUIRED, false);
        DocumentSeriesException exInactive = assertThrows(DocumentSeriesException.class,
                () -> DocumentSeriesFormatter.computeNext(inactive, T_2026_12_01, ZoneOffset.UTC));
        assertEquals(DocumentSeriesException.ErrorCode.INACTIVE, exInactive.getErrorCode());

        DocumentSeriesInfo pending = baseSeries(
                DocumentType.SALE_INVOICE.code(), "FT/{YEAR}/", null, 6, 1L, null, 0L,
                ResetPolicy.NEVER, null, RegistrationStatus.PENDING_REGISTRATION, true);
        DocumentSeriesException exPending = assertThrows(DocumentSeriesException.class,
                () -> DocumentSeriesFormatter.computeNext(pending, T_2026_12_01, ZoneOffset.UTC));
        assertEquals(DocumentSeriesException.ErrorCode.NOT_REGISTERED, exPending.getErrorCode());

        DocumentSeriesInfo exhausted = baseSeries(
                DocumentType.SALE_INVOICE.code(), "FT/{YEAR}/", null, 6, 1L, 10L, 10L,
                ResetPolicy.NEVER, null, RegistrationStatus.NOT_REQUIRED, true);
        assertEquals(OptionalLong.of(0L), exhausted.remainingCapacity());
        DocumentSeriesException exExhausted = assertThrows(DocumentSeriesException.class,
                () -> DocumentSeriesFormatter.computeNext(exhausted, T_2026_12_01, ZoneOffset.UTC));
        assertEquals(DocumentSeriesException.ErrorCode.EXHAUSTED, exExhausted.getErrorCode());

        DocumentSeriesInfo bounded = baseSeries(
                DocumentType.SALE_INVOICE.code(), "FT/{YEAR}/", null, 6, 1L, 10L, 7L,
                ResetPolicy.NEVER, null, RegistrationStatus.NOT_REQUIRED, true);
        assertEquals(OptionalLong.of(3L), bounded.remainingCapacity());
        assertTrue(bounded.isUsed());
        assertFalse(inactive.isIssuable(T_2026_12_01));
    }

    private static DocumentSeriesInfo baseSeries(
            String docType,
            String prefix,
            String suffix,
            int padding,
            long startNumber,
            Long endNumber,
            long currentIndex,
            ResetPolicy resetPolicy,
            Instant lastResetDate,
            RegistrationStatus regStatus,
            boolean active
    ) {
        return new DocumentSeriesInfo(
                "ser-1",
                DocumentSeriesInfo.DEFAULT_COMPANY,
                "S01",
                "POS02",
                "pt-PT",
                docType,
                "2026A",
                "Test Series",
                prefix,
                suffix,
                "/",
                padding,
                startNumber,
                endNumber,
                currentIndex,
                1,
                resetPolicy,
                lastResetDate,
                "JF839201",
                regStatus,
                T_2026_12_01,
                true,
                true,
                null,
                null,
                active,
                T_2026_12_01,
                T_2026_12_01
        );
    }
}
