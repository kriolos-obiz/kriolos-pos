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
 * Outbound Hexagonal Port (SPI) for registering or closing/cancelling a {@link DocumentSeriesInfo}
 * with a national tax authority web service (e.g. Portugal AT {@code SeriesWS} for ATCUD validation
 * codes, Cabo Verde DNRE e-Fatura / LED API).
 */
public interface FiscalSeriesRegistrationPort {

    /**
     * BCP 47 locale identifier handled by this fiscal adapter (e.g. {@code "pt-PT"}, {@code "pt-CV"}).
     */
    String localeCode();

    /**
     * Communicates the series to the external tax authority API and returns the certification result.
     */
    RegistrationResult registerSeries(DocumentSeriesInfo series) throws DocumentSeriesException;

    /**
     * Notifies the external tax authority API when a series is closed ({@code active = false}) or cancelled.
     */
    default RegistrationResult closeOrCancelSeries(DocumentSeriesInfo series, String reason)
            throws DocumentSeriesException {
        return new RegistrationResult(
                series.fiscalCertificationCode(),
                series.isUsed() ? series.registrationStatus() : RegistrationStatus.CANCELLED,
                Instant.now(),
                "No remote close action required"
        );
    }

    /**
     * Immutable outcome returned by a {@link FiscalSeriesRegistrationPort} invocation.
     */
    record RegistrationResult(
            String fiscalCertificationCode,
            RegistrationStatus status,
            Instant registeredAt,
            String providerMessage
    ) {
        public RegistrationResult {
            Objects.requireNonNull(status, "status must not be null");
            registeredAt = registeredAt == null ? Instant.now() : registeredAt;
        }
    }
}
