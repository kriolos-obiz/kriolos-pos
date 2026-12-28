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
import com.openbravo.pos.spi.core.PluginManager;
import com.openbravo.pos.spi.localization.LocalizationProvider;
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
 * Supports both manual Legacy configuration and {@link LocalizationProvider} SPI mode.
 *
 * @author KriolOS POS
 */
public class SystemSettings {

    public static final String KEY_LOCALE_PROVIDER_MODE = "locale.provider.mode";
    public static final String KEY_LOCALE_SPI_ID = "locale.provider.spi.id";
    public static final String MODE_LEGACY = "legacy";
    public static final String MODE_SPI = "spi";

    private static final Logger LOGGER = Logger.getLogger(SystemSettings.class.getName());

    public static void applySystemProperties(BootstrapConfig config) {
        if (config == null) {
            return;
        }
        if (!applySpiLocalization(config)) {
            applyLocale(config);
            applyFormats(config);
        }
        applyPosTheme(config.getUiTheme());
    }

    public static void applySystemProperties(AppConfig config) {
        applySystemProperties((BootstrapConfig) config);
    }

    /**
     * Applies localization and formatters from the configured {@link LocalizationProvider} SPI
     * when {@code locale.provider.mode=spi}.
     *
     * @param config bootstrap configuration
     * @return {@code true} if an SPI provider was resolved and applied, {@code false} to fall back to legacy mode
     */
    public static boolean applySpiLocalization(BootstrapConfig config) {
        if (config == null) {
            return false;
        }
        String mode = readConfigValue(config, KEY_LOCALE_PROVIDER_MODE);
        if (!MODE_SPI.equalsIgnoreCase(mode != null ? mode.trim() : "")) {
            return false;
        }
        String spiId = readConfigValue(config, KEY_LOCALE_SPI_ID);
        if (spiId == null || spiId.isBlank()) {
            LOGGER.log(Level.WARNING, "SPI localization mode enabled but no provider ID configured; falling back to legacy");
            return false;
        }

        LocalizationProvider provider = PluginManager.getInstance()
                .getInstanceById(LocalizationProvider.class, spiId.trim());
        if (provider == null) {
            LOGGER.log(Level.WARNING, "Configured LocalizationProvider SPI not found: {0}; falling back to legacy", spiId);
            return false;
        }

        applyLocalizationProvider(provider);
        return true;
    }

    /**
     * Applies a resolved {@link LocalizationProvider} directly to {@link Locale},
     * {@link AppLocal}, and {@link Formats}.
     *
     * @param provider the active localization provider
     */
    public static void applyLocalizationProvider(LocalizationProvider provider) {
        if (provider == null) {
            return;
        }
        Locale spiLocale = provider.getLocale();
        if (spiLocale != null) {
            Locale.setDefault(spiLocale);
            Formats.setLocale(spiLocale);
        }
        AppLocal.reload();

        Formats.setIntegerFormatter(provider.getIntegerFormatter());
        Formats.setDoubleFormat(provider.getDoubleFormatter());
        Formats.setCurrencyFormat(provider.getCurrencyFormatter());
        Formats.setPercentFormatter(provider.getPercentFormatter());
        Formats.setDateFormat(provider.getDateFormatter());
        Formats.setTimeFormatter(provider.getTimeFormatter());
        Formats.setDateTimeFormatter(provider.getDateTimeFormatter());
    }

    public static void applyLocale(BootstrapConfig config) {
        if (config == null) {
            return;
        }
        resolveConfiguredLocale(config).ifPresent(locale -> {
            Locale.setDefault(locale);
            Formats.setLocale(locale);
        });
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
     * Reads a property from the persisted config file first for keys that may be
     * shadowed by JVM system properties (e.g. {@code user.language} / {@code user.country}).
     */
    public static String readConfigValue(BootstrapConfig config, String key) {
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
