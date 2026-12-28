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

import com.openbravo.pos.domain.audit.DocumentIntegrityService;
import com.openbravo.pos.ticket.immutable.TicketSnapshot;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Default global Write-Once-Read-Many (WORM) ticket security provider.
 * Uses {@link DocumentIntegrityService} to produce a deterministic canonical JSON payload
 * and a chained SHA-256 digest ({@code SHA256(previousHash + "|" + canonicalJson)}).
 */
public final class WormSha256SecurityProvider implements TicketSecurityProvider {

    public static final String REGION_GLOBAL = "GLOBAL";
    public static final String SCHEME_WORM_SHA256 = "WORM_SHA256";
    public static final String ALGORITHM_SHA256 = "SHA-256";
    public static final String GENESIS_HASH = "GENESIS";

    private final Clock clock;

    public WormSha256SecurityProvider() {
        this(Clock.systemUTC());
    }

    public WormSha256SecurityProvider(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public String regionCode() {
        return REGION_GLOBAL;
    }

    @Override
    public String scheme() {
        return SCHEME_WORM_SHA256;
    }

    @Override
    public TicketSecurityRecord sign(TicketSecurityContext context) {
        Objects.requireNonNull(context, "context must not be null");
        TicketSnapshot snapshot = context.snapshot();
        String prev = normalizePrevHash(context.previousHash());
        String canonicalJson = DocumentIntegrityService.serializeCanonicalJson(snapshot);
        String hashInput = prev + "|" + canonicalJson;
        String digest = DocumentIntegrityService.computeSha256(hashInput);
        String metadataJson = context.metadata().isEmpty()
                ? null
                : DocumentIntegrityService.serializeCanonicalJson(context.metadata());

        Instant createdAt = snapshot.finalizedAt() != null ? snapshot.finalizedAt() : Instant.now(clock);
        String recordId = UUID.nameUUIDFromBytes(
                (snapshot.id() + ":" + SCHEME_WORM_SHA256).getBytes(StandardCharsets.UTF_8)
        ).toString();

        return new TicketSecurityRecord(
                recordId,
                snapshot.id(),
                REGION_GLOBAL,
                SCHEME_WORM_SHA256,
                ALGORITHM_SHA256,
                digest,
                prev,
                null,
                canonicalJson,
                metadataJson,
                createdAt
        );
    }

    @Override
    public boolean verify(TicketSecurityContext context, TicketSecurityRecord record) {
        Objects.requireNonNull(context, "context must not be null");
        Objects.requireNonNull(record, "record must not be null");
        if (!REGION_GLOBAL.equals(record.regionCode())
                || !SCHEME_WORM_SHA256.equals(record.scheme())
                || !ALGORITHM_SHA256.equals(record.algorithm())) {
            return false;
        }
        String prev = normalizePrevHash(context.previousHash());
        if (!prev.equals(record.prevHash())) {
            return false;
        }
        String canonicalJson = DocumentIntegrityService.serializeCanonicalJson(context.snapshot());
        String expectedHash = DocumentIntegrityService.computeSha256(prev + "|" + canonicalJson);
        return MessageDigest.isEqual(
                expectedHash.getBytes(StandardCharsets.UTF_8),
                record.hashValue().getBytes(StandardCharsets.UTF_8)
        );
    }

    private static String normalizePrevHash(String previousHash) {
        return (previousHash == null || previousHash.isBlank()) ? GENESIS_HASH : previousHash;
    }
}
