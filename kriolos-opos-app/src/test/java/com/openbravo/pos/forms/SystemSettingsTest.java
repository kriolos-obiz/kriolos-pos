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
import java.io.File;
import java.util.Locale;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
}
