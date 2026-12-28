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

import com.openbravo.basic.AppLocal;
import com.openbravo.format.Formats;
import com.openbravo.pos.config.AppConfig;
import com.openbravo.pos.config.JPanelConfigLocale;
import java.awt.Component;
import java.awt.Container;
import java.io.File;
import java.util.Locale;
import javax.swing.JComboBox;
import javax.swing.JRadioButton;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link SystemSettings} locale, i18n reload, and format application (KP-254).
 */
@DisplayName("SystemSettings Reload Init Phase Tests (KP-254)")
class SystemSettingsTest {

    @Test
    @DisplayName("Applies locale, reloads AppLocal bundles (pos_messages + printer_messages), and updates Formats")
    void appliesLocaleAndFormatsDynamically(@TempDir File tempDir) {
        Locale previous = Locale.getDefault();
        try {
            AppConfig config = new AppConfig(new File(tempDir, "kriolos.properties"));
            config.setProperty("user.language", "pt");
            config.setProperty("user.country", "CV");
            config.setProperty("format.currency", "#,##0.00 CVE");

            SystemSettings.applyLocale(config);
            SystemSettings.applyFormats(config);

            assertEquals("pt", Locale.getDefault().getLanguage());
            assertEquals("CV", Locale.getDefault().getCountry());
            assertEquals("Talão de Venda Eletrónico (TVE)", AppLocal.getIntString("doc.type.sale.invoice_receipt"));
            assertTrue(Formats.CURRENCY.formatValue(12.5).endsWith("CVE"),
                    "Currency format must reflect updated format.currency pattern");

            // Switch back to English without restarting JVM
            config.setProperty("user.language", "en");
            config.setProperty("user.country", "");
            config.setProperty("format.currency", "");

            SystemSettings.applyLocale(config);
            SystemSettings.applyFormats(config);

            assertEquals("en", Locale.getDefault().getLanguage());
            assertEquals("Invoice Receipt", AppLocal.getIntString("doc.type.sale.invoice_receipt"));
        } finally {
            Locale.setDefault(previous);
            AppLocal.reload();
            Formats.setCurrencyPattern("");
        }
    }

    @Test
    @DisplayName("JPanelConfigLocale pre-selects persisted locale even when user.variant is null and JVM language differs (KP-255)")
    void configLocalePanelPreSelectsPersistedLocale(@TempDir File tempDir) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AppConfig config = new AppConfig(new File(tempDir, "kriolos.properties"));
            config.setProperty("user.language", "pt");
            config.setProperty("user.country", "CV");
            // intentionally omit user.variant

            JPanelConfigLocale panel = new JPanelConfigLocale();
            panel.loadProperties(config);

            JComboBox<?> localeCombo = findComboBoxByName(panel, "kriolos:config:locale:locale");
            assertNotNull(localeCombo, "Locale combo box must exist");
            assertTrue(localeCombo.getSelectedIndex() > 0,
                    "Configured pt_CV locale must be pre-selected instead of <Default>");
            assertFalse(panel.hasChanged(), "Panel must not be dirty immediately after loadProperties");

            // Empty language should revert selection to index 0 (<Default>)
            config.setProperty("user.language", "");
            config.setProperty("user.country", "");
            panel.loadProperties(config);
            assertEquals(0, localeCombo.getSelectedIndex(),
                    "Empty user.language must pre-select <Default> (index 0)");
        });
    }

    @Test
    @DisplayName("JPanelConfigLocale toggles Legacy vs SPI controls, lists SPI providers, and persists selection (KP-256)")
    void configLocalePanelTogglesLegacyAndSpiControls(@TempDir File tempDir) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AppConfig config = new AppConfig(new File(tempDir, "kriolos.properties"));
            JPanelConfigLocale panel = new JPanelConfigLocale();
            panel.loadProperties(config);

            JRadioButton legacyRadio = findComponentByName(panel, JRadioButton.class, "kriolos:config:locale:mode-legacy");
            JRadioButton spiRadio = findComponentByName(panel, JRadioButton.class, "kriolos:config:locale:mode-spi");
            JComboBox<?> spiCombo = findComboBoxByName(panel, "kriolos:config:locale:spi-provider");
            JComboBox<?> localeCombo = findComboBoxByName(panel, "kriolos:config:locale:locale");
            JComboBox<?> currencyCombo = findComboBoxByName(panel, "kriolos:config:locale:currency");
            JComboBox<?> dateCombo = findComboBoxByName(panel, "kriolos:config:locale:date");

            assertNotNull(legacyRadio);
            assertNotNull(spiRadio);
            assertNotNull(spiCombo);
            assertNotNull(localeCombo);
            assertNotNull(currencyCombo);
            assertNotNull(dateCombo);

            // Legacy mode default: legacy fields enabled, SPI combo disabled
            assertTrue(legacyRadio.isSelected());
            assertFalse(spiCombo.isEnabled());
            assertTrue(localeCombo.isEnabled());
            assertTrue(currencyCombo.isEnabled());
            assertTrue(dateCombo.isEnabled());

            // Switch to SPI mode: SPI combo enabled with pt-CV provider, legacy fields disabled
            spiRadio.doClick();
            assertTrue(spiRadio.isSelected());
            assertTrue(spiCombo.isEnabled());
            assertTrue(spiCombo.getItemCount() >= 1, "At least one LocalizationProvider SPI must be listed");
            assertTrue(spiCombo.getSelectedItem().toString().contains("org.kriolos.pos.l10n.ptcv"),
                    "pt-CV SPI provider must be discovered and listed");
            assertFalse(localeCombo.isEnabled(), "Legacy locale combo must be disabled in SPI mode");
            assertFalse(currencyCombo.isEnabled(), "Legacy currency combo must be disabled in SPI mode");
            assertFalse(dateCombo.isEnabled(), "Legacy date combo must be disabled in SPI mode");

            // Save and reload into a fresh panel
            panel.saveProperties(config);
            assertEquals(SystemSettings.MODE_SPI, config.getProperties().getProperty(SystemSettings.KEY_LOCALE_PROVIDER_MODE));
            assertEquals("org.kriolos.pos.l10n.ptcv", config.getProperties().getProperty(SystemSettings.KEY_LOCALE_SPI_ID));

            JPanelConfigLocale reloaded = new JPanelConfigLocale();
            reloaded.loadProperties(config);
            assertTrue(findComponentByName(reloaded, JRadioButton.class, "kriolos:config:locale:mode-spi").isSelected());
            assertTrue(findComboBoxByName(reloaded, "kriolos:config:locale:spi-provider").isEnabled());
            assertFalse(findComboBoxByName(reloaded, "kriolos:config:locale:locale").isEnabled());
        });
    }

    @Test
    @DisplayName("SystemSettings applies LocalizationProvider SPI locale and formatters when mode=spi (KP-256)")
    void applySpiLocalizationAppliesProviderLocaleAndFormatters(@TempDir File tempDir) {
        Locale previous = Locale.getDefault();
        try {
            AppConfig config = new AppConfig(new File(tempDir, "kriolos.properties"));
            config.setProperty(SystemSettings.KEY_LOCALE_PROVIDER_MODE, SystemSettings.MODE_SPI);
            config.setProperty(SystemSettings.KEY_LOCALE_SPI_ID, "org.kriolos.pos.l10n.ptcv");

            assertTrue(SystemSettings.applySpiLocalization(config),
                    "SPI localization must resolve and apply org.kriolos.pos.l10n.ptcv");
            assertEquals("pt", Locale.getDefault().getLanguage());
            assertEquals("CV", Locale.getDefault().getCountry());
            assertEquals("1.500$", Formats.CURRENCY.formatValue(1500.0),
                    "Currency formatter must come from PtCvLocalizationProvider SPI");
        } finally {
            Locale.setDefault(previous);
            Formats.setLocale(previous);
            AppLocal.reload();
            Formats.setCurrencyPattern("");
        }
    }

    private static JComboBox<?> findComboBoxByName(Container root, String name) {
        return findComponentByName(root, JComboBox.class, name);
    }

    private static <T extends Component> T findComponentByName(Container root, Class<T> type, String name) {
        for (Component child : root.getComponents()) {
            if (type.isInstance(child) && name.equals(child.getName())) {
                return type.cast(child);
            }
            if (child instanceof Container container) {
                T found = findComponentByName(container, type, name);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
