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

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Bootstrap context passed to {@link JournalProvider#create(JournalContext)}.
 * Setting {@code enabled = false} forces {@link JournalServiceRegistry} to return
 * {@link NoOpJournalService#INSTANCE} even when providers are present on the classpath.
 */
public record JournalContext(
        boolean enabled,
        String preferredProviderId,
        Map<String, Object> attributes
) {
    public static final String ATTR_SESSION = "session";

    public JournalContext {
        attributes = attributes == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(attributes));
    }

    public static JournalContext disabled() {
        return new JournalContext(false, null, Map.of());
    }

    public static JournalContext enabledWith(String key, Object value) {
        Map<String, Object> map = new LinkedHashMap<>();
        if (key != null && value != null) {
            map.put(key, value);
        }
        return new JournalContext(true, null, map);
    }

    public <T> Optional<T> attribute(String key, Class<T> type) {
        Object val = attributes.get(key);
        return type.isInstance(val) ? Optional.of(type.cast(val)) : Optional.empty();
    }
}
