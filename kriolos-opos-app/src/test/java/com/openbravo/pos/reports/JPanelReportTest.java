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

package com.openbravo.pos.reports;

import com.openbravo.data.loader.BaseSentence;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.BorderLayout;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Headless unit tests for {@link JPanelReport}.
 */
class JPanelReportTest {

    private JPanelReport panel;

    @BeforeEach
    void setUp() {
        panel = new JPanelReport() {
            @Override
            protected String getReport() {
                return "test-report";
            }

            @Override
            protected String getResourceBundle() {
                return null;
            }

            @Override
            protected BaseSentence<?> getSentence() {
                return null;
            }

            @Override
            protected ReportFields getReportFields() {
                return null;
            }

            @Override
            public String getTitle() {
                return "Test Report";
            }
        };
    }

    @Test
    @DisplayName("Should initialize programmatic layout and anchor canonical Rule 7.2 URN identifiers")
    void shouldInitializeLayoutAndUrns() {
        assertSame(panel, panel.getBean());
        assertSame(panel, panel.getComponent());
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals("kriolos:reports:report-panel", panel.getName());

        assertNotNull(panel.getFilterPanel());
        assertInstanceOf(BorderLayout.class, panel.getFilterPanel().getLayout());
        assertEquals("kriolos:reports:filter-panel", panel.getFilterPanel().getName());

        assertNotNull(panel.getBtnRun());
        assertEquals("kriolos:reports:btn-run", panel.getBtnRun().getName());

        assertNotNull(panel.getBtnToggleFilter());
        assertEquals("kriolos:reports:btn-toggle-filter", panel.getBtnToggleFilter().getName());
        assertTrue(panel.getBtnToggleFilter().isSelected());
        assertTrue(panel.getFilterPanel().isVisible());
    }

    @Test
    @DisplayName("Should toggle filter panel visibility and deactivate cleanly")
    void shouldToggleFilterAndDeactivate() {
        panel.setVisibleFilter(false);
        assertFalse(panel.getBtnToggleFilter().isSelected());
        assertFalse(panel.getFilterPanel().isVisible());

        panel.setVisibleFilter(true);
        assertTrue(panel.getBtnToggleFilter().isSelected());
        assertTrue(panel.getFilterPanel().isVisible());

        panel.setVisibleButtonFilter(false);
        assertFalse(panel.getBtnToggleFilter().isVisible());

        assertTrue(panel.deactivate());
    }
}
