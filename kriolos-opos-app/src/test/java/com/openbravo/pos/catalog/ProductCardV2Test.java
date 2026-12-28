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
package com.openbravo.pos.catalog;

import java.awt.Component;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Headless EDT tests for {@link ProductCardV2} HTML rendering and placeholder initials (KP-253).
 */
@DisplayName("ProductCardV2 HTML Display & Initials Tests (KP-253)")
class ProductCardV2Test {

    @Test
    @DisplayName("Renders custom HTML display cleanly and extracts initials from original product name")
    void rendersHtmlDisplayAndUsesOriginalNameForInitials() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CatalogItem item = new CatalogItem("<html><b><font color=#3333ff>Past Natas");
            item.setName("Pastel de Natas");
            item.setPrice("1,20 €");

            ProductCardV2 card = new ProductCardV2(item, ProductCardV2.ViewMode.DETAILED, null);
            List<JLabel> labels = collectLabels(card);

            assertEquals("PD", labels.get(0).getText(),
                    "Initials must be extracted from original product name 'Pastel de Natas'");
            assertEquals("<html><center><b><font color=#3333ff>Past Natas</center></html>",
                    labels.get(1).getText(),
                    "Custom Swing HTML display must be rendered without escaping tags");
            assertFalse(labels.get(1).getText().contains("&lt;"),
                    "HTML tags must not be escaped as literal text");
        });
    }

    @Test
    @DisplayName("Strips HTML tags when fallback initials are derived from text without explicit name")
    void stripsHtmlTagsForFallbackInitialsWhenNameAbsent() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CatalogItem item = new CatalogItem("<html><font size=+2>BF");
            item.setPrice("80,00 €");

            ProductCardV2 card = new ProductCardV2(item, ProductCardV2.ViewMode.DETAILED, null);
            List<JLabel> labels = collectLabels(card);

            assertEquals("BF", labels.get(0).getText(),
                    "Fallback initials must strip HTML tags instead of yielding '<S'");
            assertEquals("<html><center><font size=+2>BF</center></html>", labels.get(1).getText());
        });
    }

    @Test
    @DisplayName("Hides empty <html> stub below product image")
    void hidesEmptyHtmlStubBelowImage() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CatalogItem item = new CatalogItem("<html>");
            item.setName("Croissant");
            item.setImage(new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB));
            item.setPrice("90,00 €");

            ProductCardV2 card = new ProductCardV2(item, ProductCardV2.ViewMode.DETAILED, null);
            List<JLabel> labels = collectLabels(card);

            assertEquals("", labels.get(1).getText(),
                    "Empty <html> stub must render empty text instead of literal '<html>'");
        });
    }

    @Test
    @DisplayName("Escapes special characters in plain-text product names")
    void escapesPlainTextSafely() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CatalogItem item = new CatalogItem("Bolo & Doce <Especial>");
            item.setName("Bolo Amendoa");
            item.setPrice("402,50 €");

            ProductCardV2 card = new ProductCardV2(item, ProductCardV2.ViewMode.DETAILED, null);
            List<JLabel> labels = collectLabels(card);

            assertEquals("BA", labels.get(0).getText());
            assertTrue(labels.get(1).getText().contains("Bolo &amp; Doce &lt;Especial&gt;"),
                    "Plain text without leading <html> must still be safely HTML-escaped");
        });
    }

    private static List<JLabel> collectLabels(Container root) {
        List<JLabel> result = new ArrayList<>();
        for (Component child : root.getComponents()) {
            if (child instanceof JLabel label) {
                result.add(label);
            } else if (child instanceof Container container) {
                result.addAll(collectLabels(container));
            }
        }
        return result;
    }
}
