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
import com.openbravo.pos.docseries.DataLogicDocumentSeries;
import com.openbravo.pos.docseries.DocumentSeriesInfo;
import com.openbravo.pos.docseries.DocumentType;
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

@DisplayName("DocumentSeriesPanel Headless EDT Admin UI Tests (KP-226)")
class DocumentSeriesPanelTest extends AbstractLiquibaseDatabaseTest {

    @Test
    @DisplayName("Bootstraps pt-PT locale, registers ATCUD code, previews, locks used series, and toggles active = false")
    void fullAdminWorkflowOnEdt() throws Exception {
        DataLogicDocumentSeries service = new DataLogicDocumentSeries(session());

        SwingUtilities.invokeAndWait(() -> {
            try {
                DocumentSeriesPanel panel = new DocumentSeriesPanel(service);
                assertEquals("kriolos:admin:doc-series:panel", panel.getName());
                assertEquals("kriolos:admin:doc-series:table", panel.getSeriesTable().getName());

                // 1. Bootstrap pt-PT for 2026
                panel.getBootstrapLocaleCombo().setSelectedItem("pt-PT");
                panel.getBootstrapYearField().setText("2026");
                panel.performBootstrap();

                assertEquals(9, panel.getSeriesTable().getRowCount());
                DocumentSeriesInfo selected = panel.getSelectedSeries();
                assertNotNull(selected);
                assertEquals(RegistrationStatus.PENDING_REGISTRATION, selected.registrationStatus());
                assertTrue(panel.getPrefixTemplateField().isEnabled());
                assertTrue(panel.getDeleteButton().isEnabled());

                // 2. Preview renders formatted number without mutating current_index
                panel.updatePreview();
                assertTrue(panel.getPreviewText().contains("2026A/000001"),
                        "Unexpected preview: " + panel.getPreviewText());

                // 3. Register fiscal certification code (AT ATCUD)
                panel.registerFiscalCode("JF839201");
                DocumentSeriesInfo registered = panel.getSelectedSeries();
                assertEquals(RegistrationStatus.REGISTERED, registered.registrationStatus());
                assertEquals("JF839201", registered.fiscalCertificationCode());

                // 4. Allocate #1 from that series -> reload -> verify UI locks structural fields & Delete
                service.allocateNext(new AllocateDocumentNumberCommand(
                        registered.docType(), "DEFAULT", "ALL", "ALL",
                        Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC));
                panel.reloadSeries();

                // Select the used series row
                for (int r = 0; r < panel.getSeriesTable().getRowCount(); r++) {
                    panel.getSeriesTable().setRowSelectionInterval(r, r);
                    if (panel.getSelectedSeries().id().equals(registered.id())) {
                        break;
                    }
                }
                assertTrue(panel.getSelectedSeries().isUsed());
                assertFalse(panel.getPrefixTemplateField().isEnabled(),
                        "Prefix template must be locked once series has issued documents");
                assertFalse(panel.getDeleteButton().isEnabled(),
                        "Delete must be disabled once series has issued documents");

                // 5. One-click active = false toggle works even on used series
                assertTrue(panel.getToggleActiveButton().isEnabled());
                panel.performToggleActive();
                assertFalse(panel.getSelectedSeries().active());
                assertFalse(service.findById(registered.id()).orElseThrow().active());
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        });
    }
}
