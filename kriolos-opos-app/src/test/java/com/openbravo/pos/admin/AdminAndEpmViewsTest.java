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

package com.openbravo.pos.admin;

import com.openbravo.data.user.DirtyManager;
import com.openbravo.pos.epm.BreaksView;
import com.openbravo.pos.epm.LeavesView;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Headless unit tests for {@link PeopleView}, {@link ResourcesView},
 * {@link BreaksView}, and {@link LeavesView}.
 */
class AdminAndEpmViewsTest {

    @Test
    @DisplayName("Should initialize PeopleView layout, URNs, and state transitions")
    void shouldVerifyPeopleView() {
        DirtyManager dirty = new DirtyManager();
        PeopleView view = new PeopleView(dirty);

        assertSame(view, view.getComponent());
        assertEquals("kriolos:admin:people-view", view.getName());
        assertEquals("kriolos:admin:people-tabs", view.getTabbedPane().getName());
        assertEquals("kriolos:admin:people-name", view.getNameField().getName());
        assertEquals("kriolos:admin:people-card", view.getCardField().getName());
        assertEquals("kriolos:admin:people-role", view.getRoleComboBox().getName());
        assertEquals("kriolos:admin:people-visible", view.getVisibleCheckBox().getName());
        assertEquals("kriolos:admin:people-password-button", view.getPasswordButton().getName());

        view.writeValueInsert();
        assertTrue(view.getNameField().isEnabled());
        assertTrue(view.getVisibleCheckBox().isSelected());
    }

    @Test
    @DisplayName("Should initialize ResourcesView layout, URNs, and type switching")
    void shouldVerifyResourcesView() {
        DirtyManager dirty = new DirtyManager();
        ResourcesView view = new ResourcesView(dirty);

        assertSame(view, view.getComponent());
        assertEquals("kriolos:admin:resources-view", view.getName());
        assertEquals("kriolos:admin:resources-name", view.getNameField().getName());
        assertEquals("kriolos:admin:resources-type", view.getTypeComboBox().getName());
        assertEquals("kriolos:admin:resources-read-script", view.getReadScriptButton().getName());
        assertEquals("kriolos:admin:resources-container", view.getContainerPanel().getName());

        view.writeValueInsert();
        assertTrue(view.getNameField().isEnabled());
    }

    @Test
    @DisplayName("Should initialize BreaksView layout, URNs, and validation")
    void shouldVerifyBreaksView() {
        DirtyManager dirty = new DirtyManager();
        BreaksView view = new BreaksView(dirty);

        assertSame(view, view.getComponent());
        assertEquals("kriolos:epm:breaks-view", view.getName());
        view.writeValueInsert();
        assertFalse(view.isDataValid());
    }

    @Test
    @DisplayName("Should initialize LeavesView layout, URNs, and validation")
    void shouldVerifyLeavesView() {
        DirtyManager dirty = new DirtyManager();
        LeavesView view = new LeavesView(dirty);

        assertSame(view, view.getComponent());
        assertEquals("kriolos:epm:leaves-view", view.getName());
        assertEquals("kriolos:epm:leaves-start-date-button", view.getBtnStartDate().getName());
        assertEquals("kriolos:epm:leaves-end-date-button", view.getBtnEndDate().getName());

        view.writeValueInsert();
        assertFalse(view.isDataValid());
    }
}
