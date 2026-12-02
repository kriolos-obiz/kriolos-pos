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
import com.openbravo.pos.journal.DataLogicJournal;
import com.openbravo.pos.spi.journal.JournalChainVerificationResult;
import com.openbravo.pos.spi.journal.JournalEntry;
import com.openbravo.pos.spi.journal.JournalEventType;
import com.openbravo.pos.spi.journal.NoOpJournalService;
import com.openbravo.pos.spi.journal.RecordJournalEventCommand;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("AuditJournalPanel Headless EDT Viewer Tests (KP-230)")
class AuditJournalPanelTest extends AbstractLiquibaseDatabaseTest {

    @Test
    @DisplayName("Displays filtered events, inspects JSON payload, verifies intact & tampered chains, and handles disabled mode")
    void viewerWorkflowAndDisabledModeOnEdt() throws Exception {
        DataLogicJournal journal = new DataLogicJournal(session());
        JournalEntry e1 = journal.record(RecordJournalEventCommand.of(
                JournalEventType.SALES_ORDER_COMPLETED,
                "user-1", "POS-01", "LOC-01", "tkt-100",
                "{\"docNumber\":\"FS/2026/000001\",\"grandTotal\":25.50}"));
        journal.record(RecordJournalEventCommand.of(
                JournalEventType.CASH_DRAWER_OPENED,
                "user-2", "POS-02", "LOC-01", null,
                "{\"reason\":\"Change\"}"));

        SwingUtilities.invokeAndWait(() -> {
            // 1. Disabled mode (NoOpJournalService)
            AuditJournalPanel disabledPanel = new AuditJournalPanel(NoOpJournalService.INSTANCE);
            assertEquals("kriolos:admin:audit-journal:panel", disabledPanel.getName());
            disabledPanel.performSearch();
            assertEquals(0, disabledPanel.getJournalTable().getRowCount());
            assertTrue(disabledPanel.performVerifyChain().valid());

            // 2. Enabled mode: search all, filter by eventType, inspect payload, verify intact chain
            AuditJournalPanel panel = new AuditJournalPanel(journal);
            panel.performSearch();
            assertEquals(2, panel.getJournalTable().getRowCount());

            panel.getEventTypeFilter().setSelectedItem(JournalEventType.SALES_ORDER_COMPLETED.code());
            panel.performSearch();
            assertEquals(1, panel.getJournalTable().getRowCount());
            assertTrue(panel.getPayloadInspectorText().contains("FS/2026/000001"));

            JournalChainVerificationResult ok = panel.performVerifyChain();
            assertTrue(ok.valid());
            assertEquals(2L, ok.entriesChecked());
        });

        // 3. Out-of-band SQL tampering -> UI verification flags violation
        execSql("UPDATE pos_journal SET payload_json = '{\"tampered\":true}' WHERE event_id = '" + e1.eventId() + "'");
        SwingUtilities.invokeAndWait(() -> {
            AuditJournalPanel panel = new AuditJournalPanel(journal);
            JournalChainVerificationResult broken = panel.performVerifyChain();
            assertFalse(broken.valid());
            assertEquals(e1.eventId(), broken.firstBrokenEventId());
            assertTrue(panel.getStatusText().contains(e1.eventId()));
        });
    }
}
