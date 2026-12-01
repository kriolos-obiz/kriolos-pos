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

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Registry orchestrating one or more {@link TicketSecurityProvider} implementations.
 * Guarantees unique scheme registration so multiple country/region providers can coexist
 * on the same finalized ticket in {@code ticketsecurity}.
 */
public final class TicketSecurityRegistry {

    private final Map<String, TicketSecurityProvider> providersByScheme;

    public TicketSecurityRegistry(List<TicketSecurityProvider> providers) {
        Objects.requireNonNull(providers, "providers must not be null");
        Map<String, TicketSecurityProvider> map = new LinkedHashMap<>();
        for (TicketSecurityProvider provider : providers) {
            Objects.requireNonNull(provider, "provider must not be null");
            String scheme = Objects.requireNonNull(provider.scheme(), "provider.scheme() must not be null");
            if (map.putIfAbsent(scheme, provider) != null) {
                throw new IllegalArgumentException("Duplicate TicketSecurityProvider scheme: " + scheme);
            }
        }
        this.providersByScheme = Collections.unmodifiableMap(map);
    }

    /**
     * Creates a default registry containing only {@link WormSha256SecurityProvider}.
     */
    public static TicketSecurityRegistry defaultRegistry() {
        return new TicketSecurityRegistry(List.of(new WormSha256SecurityProvider()));
    }

    public List<TicketSecurityProvider> providers() {
        return List.copyOf(providersByScheme.values());
    }

    public Optional<TicketSecurityProvider> findByScheme(String scheme) {
        return Optional.ofNullable(providersByScheme.get(scheme));
    }

    /**
     * Signs the given ticket context with all registered providers.
     */
    public List<TicketSecurityRecord> signAll(TicketSecurityContext context) {
        Objects.requireNonNull(context, "context must not be null");
        List<TicketSecurityRecord> records = new ArrayList<>(providersByScheme.size());
        for (TicketSecurityProvider provider : providersByScheme.values()) {
            records.add(provider.sign(context));
        }
        return List.copyOf(records);
    }

    /**
     * Verifies all provided security records against their matching registered provider.
     * Returns {@code false} if any record fails verification or has no registered provider.
     */
    public boolean verifyAll(TicketSecurityContext context, List<TicketSecurityRecord> records) {
        Objects.requireNonNull(context, "context must not be null");
        Objects.requireNonNull(records, "records must not be null");
        if (records.isEmpty()) {
            return false;
        }
        for (TicketSecurityRecord record : records) {
            TicketSecurityProvider provider = providersByScheme.get(record.scheme());
            if (provider == null || !provider.verify(context, record)) {
                return false;
            }
        }
        return true;
    }
}
