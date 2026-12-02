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
package com.openbravo.pos.admin;

import com.openbravo.pos.data.AbstractLiquibaseDatabaseTest;
import com.openbravo.pos.docseries.AllocateDocumentNumberCommand;
import com.openbravo.pos.docseries.BootstrapLocaleSeriesCommand;
import com.openbravo.pos.docseries.DataLogicDocumentSeries;
import com.openbravo.pos.docseries.DocumentSeriesInfo;
import com.openbravo.pos.docseries.RegistrationStatus;
import java.time.Instant;
import java.time.ZoneOffset;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("DocumentSeriesPanel (JPanelTable + DocumentSeriesView) Headless EDT Tests (KP-236)")
class DocumentSeriesPanelTest extends AbstractLiquibaseDatabaseTest {

    @Test
    @DisplayName("Loads series in JPanelTable chrome, previews, registers fiscal code, locks used series, and toggles active = false")
    void fullJPanelTableWorkflowOnEdt() throws Exception {
        DataLogicDocumentSeries service = new DataLogicDocumentSeries(session());
        service.bootstrapLocale(new BootstrapLocaleSeriesCommand("pt-PT", "DEFAULT", "ALL", "ALL", 2026));

        SwingUtilities.invokeAndWait(() -> {
            try {
                DocumentSeriesPanel panel = new DocumentSeriesPanel(service);
                assertEquals("kriolos:admin:doc-series:panel", panel.getName());
                assertEquals("kriolos:admin:doc-series:editor", panel.getDocumentSeriesView().getName());

                panel.activate();
                assertEquals(9, panel.getLoadedSeriesCount());

                DocumentSeriesInfo selected = panel.getSelectedSeries();
                assertNotNull(selected);
                assertEquals(RegistrationStatus.PENDING_REGISTRATION, selected.registrationStatus());
                assertTrue(panel.getDocumentSeriesView().getPrefixTemplateField().isEnabled());
                assertTrue(panel.getDocumentSeriesView().getPreviewText().contains("2026A/000001"));

                // Register fiscal certification code
                panel.registerFiscalCode("JF839201");
                DocumentSeriesInfo registered = service.findById(selected.id()).orElseThrow();
                assertEquals(RegistrationStatus.REGISTERED, registered.registrationStatus());
                assertEquals("JF839201", registered.fiscalCertificationCode());

                // Allocate #1 -> verify EditorRecord locks structural fields
                service.allocateNext(new AllocateDocumentNumberCommand(
                        registered.docType(), "DEFAULT", "ALL", "ALL",
                        Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC));
                DocumentSeriesInfo used = service.findById(registered.id()).orElseThrow();
                panel.getDocumentSeriesView().writeValueEdit(used);
                assertFalse(panel.getDocumentSeriesView().getPrefixTemplateField().isEnabled(),
                        "Prefix template must be locked once series has issued documents");

                // One-click active = false toggle works even on used series
                panel.performToggleActive();
                assertFalse(service.findById(registered.id()).orElseThrow().active());
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        });
    }
}
