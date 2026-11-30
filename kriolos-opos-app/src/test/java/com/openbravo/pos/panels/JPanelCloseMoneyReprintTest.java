//    KriolOS POS
//    Copyright (c) 2019-2026 KriolOS
//
//    This program is free software: you can redistribute it and/or modify
//    it under the terms of the GNU General Public License as published by
//    the Free Software Foundation, either version 3 of the License, or
//    (at your option) any later version.
//
//    This program is distributed in the hope that it will be useful,
//    but WITHOUT ANY WARRANTY; without even the implied warranty of
//    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
//    GNU General Public License for more details.
//
//    You should have received a copy of the GNU General Public License
//    along with this program.  If not, see <http://www.gnu.org/licenses/>.

package com.openbravo.pos.panels;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.BorderLayout;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Headless unit tests for {@link JPanelCloseMoneyReprint}.
 */
class JPanelCloseMoneyReprintTest {

    private JPanelCloseMoneyReprint panel;

    @BeforeEach
    void setUp() {
        panel = new JPanelCloseMoneyReprint();
    }

    @Test
    @DisplayName("Should initialize programmatic layout and anchor canonical Rule 7.2 URN identifiers")
    void shouldInitializeLayoutAndUrns() {
        assertSame(panel, panel.getBean());
        assertSame(panel, panel.getComponent());
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals("kriolos:panels:close-money-reprint-panel", panel.getName());

        assertNotNull(panel.getTxtSequence());
        assertEquals("kriolos:panels:input-sequence", panel.getTxtSequence().getName());
        assertFalse(panel.getTxtSequence().isEditable());

        assertNotNull(panel.getBtnFindSequence());
        assertEquals("kriolos:panels:btn-find-sequence", panel.getBtnFindSequence().getName());

        assertNotNull(panel.getTxtMinDate());
        assertEquals("kriolos:panels:input-min-date", panel.getTxtMinDate().getName());

        assertNotNull(panel.getTxtMaxDate());
        assertEquals("kriolos:panels:input-max-date", panel.getTxtMaxDate().getName());

        assertNotNull(panel.getTicketTable());
        assertEquals("kriolos:panels:table-tickets", panel.getTicketTable().getName());

        assertNotNull(panel.getSalesTable());
        assertEquals("kriolos:panels:table-sales", panel.getSalesTable().getName());

        assertNotNull(panel.getBtnPrint());
        assertEquals("kriolos:panels:btn-print", panel.getBtnPrint().getName());
        assertFalse(panel.getBtnPrint().isEnabled());
    }

    @Test
    @DisplayName("Should deactivate cleanly")
    void shouldDeactivateCleanly() {
        assertTrue(panel.deactivate());
        assertEquals("", panel.getInputSequence());
    }
}
