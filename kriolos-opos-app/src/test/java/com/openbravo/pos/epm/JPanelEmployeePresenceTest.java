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

package com.openbravo.pos.epm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.BorderLayout;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Headless unit tests for {@link JPanelEmployeePresence}.
 */
class JPanelEmployeePresenceTest {

    private JPanelEmployeePresence panel;

    @BeforeEach
    void setUp() {
        panel = new JPanelEmployeePresence();
    }

    @Test
    @DisplayName("Should initialize programmatic layout and anchor canonical Rule 7.2 URN identifiers")
    void shouldInitializeLayoutAndUrns() {
        assertSame(panel, panel.getBean());
        assertSame(panel, panel.getComponent());
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals("kriolos:epm:presence-panel", panel.getName());

        assertNotNull(panel.getMessageLabel());
        assertEquals("kriolos:epm:lbl-message", panel.getMessageLabel().getName());

        assertNotNull(panel.getBtnCheckIn());
        assertEquals("kriolos:epm:btn-checkin", panel.getBtnCheckIn().getName());
        assertEquals("Check In", panel.getBtnCheckIn().getText());

        assertNotNull(panel.getBtnCheckOut());
        assertEquals("kriolos:epm:btn-checkout", panel.getBtnCheckOut().getName());
        assertEquals("Check Out", panel.getBtnCheckOut().getText());

        assertNotNull(panel.getScrollBreaks());
        assertEquals("kriolos:epm:scroll-breaks", panel.getScrollBreaks().getName());
    }

    @Test
    @DisplayName("Should deactivate cleanly")
    void shouldDeactivateCleanly() {
        assertTrue(panel.deactivate());
    }
}
