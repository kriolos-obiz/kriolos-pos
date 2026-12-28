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
 * Command to record a fiscal authority certification/validation code (e.g. Portugal AT ATCUD code
 * or Cabo Verde DNRE/LED code) obtained either from a {@link FiscalSeriesRegistrationPort}
 * web service or via manual portal registration.
 */
public record RegisterDocumentSeriesCommand(
        String seriesId,
        String fiscalCertificationCode,
        RegistrationStatus registrationStatus,
        Instant registeredAt
) {
    public RegisterDocumentSeriesCommand {
        if (seriesId == null || seriesId.isBlank()) {
            throw new IllegalArgumentException("seriesId must not be blank");
        }
        seriesId = seriesId.trim();
        registrationStatus = registrationStatus == null ? RegistrationStatus.REGISTERED : registrationStatus;
        if (registrationStatus == RegistrationStatus.REGISTERED
                && (fiscalCertificationCode == null || fiscalCertificationCode.isBlank())) {
            throw new IllegalArgumentException("fiscalCertificationCode must not be blank when status is REGISTERED");
        }
        if (fiscalCertificationCode != null) {
            fiscalCertificationCode = fiscalCertificationCode.trim();
        }
        registeredAt = registeredAt == null ? Instant.now() : registeredAt;
    }
}
