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
import java.time.ZonedDateTime;
import java.util.Objects;

/**
 * Pure, thread-safe formatting and next-sequence calculation engine for {@link DocumentSeriesInfo}.
 * <p>
 * Supported template placeholders in {@code prefix_template} and {@code suffix_template}:
 * <ul>
 *   <li>{@code {DOC_CODE}} — standard acronym for {@code doc_type} (e.g. {@code FT}, {@code FS}, {@code TP})</li>
 *   <li>{@code {CODE}} — series code (e.g. {@code 2026A})</li>
 *   <li>{@code {STORE_CODE}} — store scope identifier</li>
 *   <li>{@code {TERMINAL_CODE}} — terminal scope identifier</li>
 *   <li>{@code {YEAR}} — 4-digit year (e.g. {@code 2026})</li>
 *   <li>{@code {YY}} — 2-digit year (e.g. {@code 26})</li>
 *   <li>{@code {MONTH}} — 2-digit zero-padded month ({@code 01}-{@code 12})</li>
 *   <li>{@code {DAY}} — 2-digit zero-padded day ({@code 01}-{@code 31})</li>
 *   <li>{@code {SEP}} — series {@code separator_char}</li>
 * </ul>
 */
public final class DocumentSeriesFormatter {

    private DocumentSeriesFormatter() {
    }

    /**
     * Computes the next {@link IssuedDocumentNumber} for {@code series} at {@code timestamp},
     * enforcing validity window, active status, fiscal registration status, reset policy,
     * and {@code end_number} ceiling.
     */
    public static IssuedDocumentNumber computeNext(
            DocumentSeriesInfo series,
            Instant timestamp,
            ZoneId zoneId
    ) throws DocumentSeriesException {
        Objects.requireNonNull(series, "series must not be null");
        Instant effectiveTime = timestamp == null ? Instant.now() : timestamp;
        ZoneId effectiveZone = zoneId == null ? ZoneId.systemDefault() : zoneId;

        if (!series.active()) {
            throw new DocumentSeriesException(
                    DocumentSeriesException.ErrorCode.INACTIVE,
                    "Document series '" + series.code() + "' (" + series.id() + ") is inactive");
        }
        if (!series.registrationStatus().isIssuable()) {
            throw new DocumentSeriesException(
                    DocumentSeriesException.ErrorCode.NOT_REGISTERED,
                    "Document series '" + series.code() + "' (" + series.id()
                            + ") has registration status " + series.registrationStatus()
                            + " and cannot issue documents until registered");
        }
        if (!series.isWithinValidityWindow(effectiveTime)) {
            throw new DocumentSeriesException(
                    DocumentSeriesException.ErrorCode.OUTSIDE_VALIDITY_WINDOW,
                    "Document series '" + series.code() + "' (" + series.id()
                            + ") is outside its configured validity window at " + effectiveTime);
        }

        boolean wasReset = series.currentIndex() > 0
                && series.resetPolicy().shouldReset(series.lastResetDate(), effectiveTime, effectiveZone);

        long nextSequence;
        if (series.currentIndex() == 0 || wasReset) {
            nextSequence = series.startNumber();
        } else {
            nextSequence = series.currentIndex() + series.incrementBy();
        }

        if (series.endNumber() != null && nextSequence > series.endNumber()) {
            throw new DocumentSeriesException(
                    DocumentSeriesException.ErrorCode.EXHAUSTED,
                    "Document series '" + series.code() + "' (" + series.id()
                            + ") exhausted: next sequence " + nextSequence
                            + " exceeds end_number " + series.endNumber());
        }

        String formatted = formatNumber(series, nextSequence, effectiveTime, effectiveZone);
        return new IssuedDocumentNumber(
                series.id(),
                series.docType(),
                series.code(),
                nextSequence,
                formatted,
                series.fiscalCertificationCode(),
                series.requiresCryptoHash(),
                effectiveTime,
                wasReset
        );
    }

    /**
     * Formats {@code sequenceNumber} according to {@code series} templates and padding rules.
     */
    public static String formatNumber(
            DocumentSeriesInfo series,
            long sequenceNumber,
            Instant timestamp,
            ZoneId zoneId
    ) {
        Objects.requireNonNull(series, "series must not be null");
        ZonedDateTime zdt = (timestamp == null ? Instant.now() : timestamp)
                .atZone(zoneId == null ? ZoneId.systemDefault() : zoneId);

        String prefixTemplate = (series.prefixTemplate() == null || series.prefixTemplate().isBlank())
                ? "{DOC_CODE} {CODE}{SEP}"
                : series.prefixTemplate();
        String suffixTemplate = series.suffixTemplate() == null ? "" : series.suffixTemplate();

        String prefix = expandTemplate(prefixTemplate, series, zdt);
        String suffix = expandTemplate(suffixTemplate, series, zdt);
        String paddedNumber = padSequence(sequenceNumber, series.paddingDigits());

        return prefix + paddedNumber + suffix;
    }

    private static String expandTemplate(String template, DocumentSeriesInfo series, ZonedDateTime zdt) {
        if (template.isEmpty()) {
            return "";
        }
        String year4 = String.format("%04d", zdt.getYear());
        String year2 = year4.substring(2);
        String month = String.format("%02d", zdt.getMonthValue());
        String day = String.format("%02d", zdt.getDayOfMonth());

        return template
                .replace("{DOC_CODE}", DocumentType.resolveAcronym(series.docType()))
                .replace("{CODE}", series.code())
                .replace("{STORE_CODE}", series.storeId())
                .replace("{TERMINAL_CODE}", series.terminalId())
                .replace("{YEAR}", year4)
                .replace("{YY}", year2)
                .replace("{MONTH}", month)
                .replace("{DAY}", day)
                .replace("{SEP}", series.separatorChar());
    }

    private static String padSequence(long sequenceNumber, int paddingDigits) {
        if (paddingDigits <= 0) {
            return Long.toString(sequenceNumber);
        }
        return String.format("%0" + paddingDigits + "d", sequenceNumber);
    }
}
