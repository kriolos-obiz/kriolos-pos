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
package com.openbravo.pos.ticket.security;

import java.time.Instant;
import java.util.Objects;

/**
 * Immutable security/integrity proof persisted in {@code ticketsecurity} (1:N with {@code tickets}).
 * Decouples cryptographic hashing and country/region-specific fiscal signatures
 * (e.g., {@code GLOBAL/WORM_SHA256}, {@code CV/CV_EFATURA}, {@code PT/PT_SAFT_RSA})
 * from ticket business data.
 */
public record TicketSecurityRecord(
        String id,
        String ticketId,
        String regionCode,
        String scheme,
        String algorithm,
        String hashValue,
        String prevHash,
        String keyVersion,
        String signedPayload,
        String metadataJson,
        Instant createdAt
) {
    public TicketSecurityRecord {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(ticketId, "ticketId must not be null");
        Objects.requireNonNull(regionCode, "regionCode must not be null");
        Objects.requireNonNull(scheme, "scheme must not be null");
        Objects.requireNonNull(algorithm, "algorithm must not be null");
        Objects.requireNonNull(hashValue, "hashValue must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
    }
}
