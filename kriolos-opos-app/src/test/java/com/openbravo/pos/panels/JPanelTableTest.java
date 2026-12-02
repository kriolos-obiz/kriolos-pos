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

import com.openbravo.data.user.EditorRecord;
import com.openbravo.data.user.ListProvider;
import com.openbravo.data.user.SaveProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.BorderLayout;
import java.awt.FlowLayout;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Headless unit tests for {@link JPanelTable}.
 */
class JPanelTableTest {

    private JPanelTable panel;

    @BeforeEach
    void setUp() {
        panel = new JPanelTable() {
            @Override
            protected void init() {
            }

            @Override
            public EditorRecord<?> getEditor() {
                return null;
            }

            @Override
            public ListProvider<?> getListProvider() {
                return null;
            }

            @Override
            public SaveProvider<?> getSaveProvider() {
                return null;
            }

            @Override
            public String getTitle() {
                return "Test Table";
            }
        };
    }

    @Test
    @DisplayName("Should initialize programmatic layout and anchor canonical Rule 7.2 URN identifiers")
    void shouldInitializeLayoutAndUrns() {
        assertSame(panel, panel.getBean());
        assertSame(panel, panel.getComponent());
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals("kriolos:panels:table-panel", panel.getName());

        assertNotNull(panel.getContainer());
        assertInstanceOf(BorderLayout.class, panel.getContainer().getLayout());
        assertEquals("kriolos:panels:table-container", panel.getContainer().getName());

        assertNotNull(panel.getToolbar());
        assertInstanceOf(FlowLayout.class, panel.getToolbar().getLayout());
        assertEquals("kriolos:panels:table-toolbar", panel.getToolbar().getName());
    }

    @Test
    @DisplayName("Should deactivate cleanly when BrowsableEditableData is not initialized")
    void shouldDeactivateCleanly() {
        assertTrue(panel.deactivate());
    }
}
