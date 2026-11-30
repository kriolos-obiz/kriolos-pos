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

package com.openbravo.pos.imports;

import com.openbravo.pos.spi.config.AppProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.BorderLayout;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

/**
 * Headless unit tests for {@link JPanelCSVCleardb}.
 */
class JPanelCSVCleardbTest {

    private JPanelCSVCleardb panel;

    @BeforeEach
    void setUp() {
        AppProperties props = mock(AppProperties.class);
        panel = new JPanelCSVCleardb(props);
    }

    @Test
    @DisplayName("Should initialize programmatic layout and anchor canonical Rule 7.2 URN identifiers")
    void shouldInitializeLayoutAndUrns() {
        assertSame(panel, panel.getComponent());
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals("kriolos:imports:csv-cleardb-panel", panel.getName());

        assertNotNull(panel.getMessageBox());
        assertEquals("kriolos:imports:txt-message", panel.getMessageBox().getName());
        assertFalse(panel.getMessageBox().isEditable());
        assertTrue(panel.getMessageBox().getText().contains("CSVImport"));

        assertNotNull(panel.getChkEnableClear());
        assertEquals("kriolos:imports:chk-enable-clear", panel.getChkEnableClear().getName());
        assertFalse(panel.getChkEnableClear().isSelected());

        assertNotNull(panel.getBtnClearDb());
        assertEquals("kriolos:imports:btn-clear-db", panel.getBtnClearDb().getName());
        assertFalse(panel.getBtnClearDb().isEnabled());
    }

    @Test
    @DisplayName("Should toggle clear button enablement when confirmation checkbox changes")
    void shouldToggleClearButtonWithCheckbox() {
        assertFalse(panel.getBtnClearDb().isEnabled());

        panel.getChkEnableClear().setSelected(true);
        assertTrue(panel.getBtnClearDb().isEnabled());

        panel.getChkEnableClear().setSelected(false);
        assertFalse(panel.getBtnClearDb().isEnabled());
    }

    @Test
    @DisplayName("Should deactivate cleanly even when not activated")
    void shouldDeactivateSafely() {
        assertTrue(panel.deactivate());
    }
}
