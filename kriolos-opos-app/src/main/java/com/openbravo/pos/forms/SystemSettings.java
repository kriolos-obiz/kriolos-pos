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
package com.openbravo.pos.forms;

import com.openbravo.app.config.LegacyBootstrapConfiguration;
import com.openbravo.basic.AppLocal;
import com.openbravo.format.Formats;
import com.openbravo.pos.config.AppConfig;
import com.openbravo.pos.spi.config.BootstrapConfig;
import com.openbravo.pos.ui.api.POSThemeManager;
import java.util.IllformedLocaleException;
import java.util.Locale;
import java.util.Optional;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Applies runtime system settings (locale, i18n bundles, number/date formats, and UI theme)
 * from {@link BootstrapConfig} during startup and logout reload phases.
 *
 * @author KriolOS POS
 */
public class SystemSettings {

    private static final Logger LOGGER = Logger.getLogger(SystemSettings.class.getName());

    public static void applySystemProperties(BootstrapConfig config) {
        if (config == null) {
            return;
        }
        applyLocale(config);
        applyFormats(config);
        applyPosTheme(config.getUiTheme());
    }

    public static void applySystemProperties(AppConfig config) {
        applySystemProperties((BootstrapConfig) config);
    }

    public static void applyLocale(BootstrapConfig config) {
        if (config == null) {
            return;
        }
        resolveConfiguredLocale(config).ifPresent(Locale::setDefault);
        AppLocal.reload();
    }

    /**
     * Resolves the explicitly persisted {@link Locale} from configuration
     * without being shadowed by JVM {@code System.getProperty("user.language")}.
     *
     * @param config bootstrap configuration
     * @return configured locale, or {@link Optional#empty()} when using system default
     */
    public static Optional<Locale> resolveConfiguredLocale(BootstrapConfig config) {
        if (config == null) {
            return Optional.empty();
        }
        String lang = readConfigValue(config, "user.language");
        if (lang == null || lang.isBlank()) {
            return Optional.empty();
        }
        String country = readConfigValue(config, "user.country");
        String variant = readConfigValue(config, "user.variant");

        try {
            Locale.Builder builder = new Locale.Builder().setLanguage(lang.trim());
            if (country != null && !country.isBlank()) {
                builder.setRegion(country.trim());
            }
            if (variant != null && !variant.isBlank()) {
                builder.setVariant(variant.trim());
            }
            return Optional.of(builder.build());
        } catch (IllformedLocaleException ex) {
            LOGGER.log(Level.WARNING, "Ignoring ill-formed locale configuration: " + lang + "_" + country, ex);
            return Optional.empty();
        }
    }

    /**
     * Reads a property from the persisted config file first for JVM-shadowed keys
     * such as {@code user.language} / {@code user.country}, avoiding accidental shadowing
     * by {@link System#getProperty(String)}.
     */
    private static String readConfigValue(BootstrapConfig config, String key) {
        if (config instanceof LegacyBootstrapConfiguration legacy) {
            Properties props = legacy.getProperties();
            if (props != null) {
                return props.getProperty(key);
            }
        }
        return config.getProperty(key);
    }

    public static void applyFormats(BootstrapConfig config) {
        if (config == null) {
            return;
        }
        Formats.setIntegerPattern(config.getProperty("format.integer"));
        Formats.setDoublePattern(config.getProperty("format.double"));
        Formats.setCurrencyPattern(config.getProperty("format.currency"));
        Formats.setPercentPattern(config.getProperty("format.percent"));
        Formats.setDatePattern(config.getProperty("format.date"));
        Formats.setTimePattern(config.getProperty("format.time"));
        Formats.setDateTimePattern(config.getProperty("format.datetime"));
    }

    public static void applyPosTheme(String themeId) {
        POSThemeManager.applyTheme(themeId);
    }
}
