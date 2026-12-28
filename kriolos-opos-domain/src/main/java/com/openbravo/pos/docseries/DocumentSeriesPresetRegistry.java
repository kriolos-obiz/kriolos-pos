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

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.ServiceLoader;

/**
 * Registry of {@link DocumentSeriesPresetProvider} implementations, combining built-in presets
 * ({@code pt-PT}, {@code pt-CV}, {@code default}) with any {@link ServiceLoader}-discovered plugins.
 */
public final class DocumentSeriesPresetRegistry {

    private final Map<String, DocumentSeriesPresetProvider> providers;

    public DocumentSeriesPresetRegistry(Map<String, DocumentSeriesPresetProvider> providers) {
        this.providers = Collections.unmodifiableMap(new LinkedHashMap<>(providers));
    }

    public static DocumentSeriesPresetRegistry createDefault() {
        Map<String, DocumentSeriesPresetProvider> map = new LinkedHashMap<>();
        for (DocumentSeriesPresetProvider builtIn : BuiltInDocumentSeriesPresets.all()) {
            map.put(normalizeKey(builtIn.localeCode()), builtIn);
        }
        ServiceLoader<DocumentSeriesPresetProvider> loader = ServiceLoader.load(DocumentSeriesPresetProvider.class);
        for (DocumentSeriesPresetProvider external : loader) {
            map.put(normalizeKey(external.localeCode()), external);
        }
        return new DocumentSeriesPresetRegistry(map);
    }

    public Optional<DocumentSeriesPresetProvider> find(String localeCode) {
        if (localeCode == null || localeCode.isBlank()) {
            return Optional.ofNullable(providers.get(normalizeKey(DocumentSeriesInfo.DEFAULT_LOCALE)));
        }
        String key = normalizeKey(localeCode);
        DocumentSeriesPresetProvider exact = providers.get(key);
        if (exact != null) {
            return Optional.of(exact);
        }
        return Optional.ofNullable(providers.get(normalizeKey(DocumentSeriesInfo.DEFAULT_LOCALE)));
    }

    public Map<String, DocumentSeriesPresetProvider> registeredProviders() {
        return providers;
    }

    private static String normalizeKey(String localeCode) {
        return localeCode.trim().replace('_', '-').toLowerCase();
    }
}
