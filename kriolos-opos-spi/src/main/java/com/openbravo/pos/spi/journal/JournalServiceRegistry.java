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
package com.openbravo.pos.spi.journal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.ServiceLoader;

/**
 * Resolves the active {@link JournalService} via {@link ServiceLoader} discovery of
 * {@link JournalProvider} implementations, falling back cleanly to {@link NoOpJournalService#INSTANCE}
 * when disabled or when no provider is installed.
 */
public final class JournalServiceRegistry {

    private JournalServiceRegistry() {
    }

    /**
     * Resolves a {@link JournalService} using {@link ServiceLoader}-discovered {@link JournalProvider}s.
     */
    public static JournalService resolve(JournalContext context) {
        List<JournalProvider> discovered = new ArrayList<>();
        for (JournalProvider provider : ServiceLoader.load(JournalProvider.class)) {
            discovered.add(provider);
        }
        return resolve(context, discovered);
    }

    /**
     * Resolves a {@link JournalService} from an explicit list of candidate providers (useful for DI & tests).
     */
    public static JournalService resolve(JournalContext context, List<JournalProvider> providers) {
        Objects.requireNonNull(context, "context must not be null");
        if (!context.enabled() || providers == null || providers.isEmpty()) {
            return NoOpJournalService.INSTANCE;
        }

        List<JournalProvider> sorted = providers.stream()
                .filter(Objects::nonNull)
                .sorted(Comparator.comparingInt(JournalProvider::priority))
                .toList();

        if (context.preferredProviderId() != null && !context.preferredProviderId().isBlank()) {
            String wanted = context.preferredProviderId().trim();
            for (JournalProvider provider : sorted) {
                if (wanted.equalsIgnoreCase(provider.providerId())) {
                    JournalService created = provider.create(context);
                    return created != null ? created : NoOpJournalService.INSTANCE;
                }
            }
            return NoOpJournalService.INSTANCE;
        }

        for (JournalProvider provider : sorted) {
            JournalService created = provider.create(context);
            if (created != null && created.isEnabled()) {
                return created;
            }
        }
        return NoOpJournalService.INSTANCE;
    }
}
