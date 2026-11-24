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

import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.modal.PosUIModal;
import com.openbravo.data.loader.QBFCompareEnum;
import com.openbravo.data.user.ListProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.swing.DefaultListModel;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Headless unit tests for {@link JEmployeeFinderPanel}.
 * Validates programmatic layout initialization, Rule 7.2 URN anchoring, QBF filter generation, and lifecycle.
 */
class JEmployeeFinderPanelTest {

    private JEmployeeFinderPanel panel;

    @BeforeEach
    void setUp() {
        panel = new JEmployeeFinderPanel();
        panel.init(null);
    }

    @Test
    @DisplayName("Should initialize panel and anchor canonical Rule 7.2 URN identifiers")
    void shouldInitializeComponentsAndAnchorUrns() {
        assertEquals("kriolos:epm:employee-finder-panel", panel.getName());

        assertNotNull(panel.getBtnExecute());
        assertEquals("kriolos:epm:btn-execute", panel.getBtnExecute().getName());

        assertNotNull(panel.getBtnReset());
        assertEquals("kriolos:epm:btn-reset", panel.getBtnReset().getName());

        assertNotNull(panel.getCmdOK());
        assertEquals("kriolos:epm:btn-ok", panel.getCmdOK().getName());
        assertFalse(panel.getCmdOK().isEnabled());

        assertNotNull(panel.getCmdCancel());
        assertEquals("kriolos:epm:btn-cancel", panel.getCmdCancel().getName());

        assertNotNull(panel.getEmployeeList());
        assertEquals("kriolos:epm:list-employees", panel.getEmployeeList().getName());

        assertNotNull(panel.getTxtName());
        assertEquals("kriolos:epm:input-name", panel.getTxtName().getName());

        assertNotNull(panel.getEditorKeys());
        assertEquals("kriolos:epm:keys", panel.getEditorKeys().getName());
    }

    @Test
    @DisplayName("Should generate valid 2-parameter QBF filter array for initial default state")
    void shouldCreateFilterWithDefaultValues() throws BasicException {
        Object value = panel.createValue();
        assertNotNull(value);
        assertInstanceOf(Object[].class, value);

        Object[] filter = (Object[]) value;
        assertEquals(2, filter.length);

        // Name empty -> COMP_NONE, null
        assertEquals(QBFCompareEnum.COMP_NONE, filter[0]);
        assertNull(filter[1]);
    }

    @Test
    @DisplayName("Should generate populated QBF filter array when name filter is provided")
    void shouldCreateFilterWithPopulatedValues() throws BasicException {
        panel.getTxtName().setText("John Doe");

        Object[] filter = (Object[]) panel.createValue();
        assertNotNull(filter);
        assertEquals(2, filter.length);

        assertEquals(QBFCompareEnum.COMP_RE, filter[0]);
        assertEquals("%John Doe%", filter[1]);
    }

    @Test
    @DisplayName("Should update selection state and enable OK button when list item is selected")
    void shouldUpdateSelectionAndEnableOk() {
        EmployeeInfoExt employee = new EmployeeInfoExt("emp-1");

        DefaultListModel<EmployeeInfoExt> model = new DefaultListModel<>();
        model.addElement(employee);
        panel.getEmployeeList().setModel(model);

        panel.getEmployeeList().setSelectedIndex(0);

        assertEquals(employee, panel.getSelectedEmployee());
        assertTrue(panel.getCmdOK().isEnabled());
    }

    @Test
    @DisplayName("Should execute search from ListProvider and update selection")
    void shouldExecuteSearchWithListProvider() throws BasicException {
        EmployeeInfoExt employee1 = new EmployeeInfoExt("emp-1");
        EmployeeInfoExt employee2 = new EmployeeInfoExt("emp-2");

        @SuppressWarnings("unchecked")
        ListProvider<EmployeeInfoExt> listProvider = mock(ListProvider.class);
        when(listProvider.loadData()).thenReturn(List.of(employee1, employee2));

        panel.setListProvider(listProvider);
        panel.executeSearch();

        assertEquals(2, panel.getEmployeeList().getModel().getSize());
        assertEquals(0, panel.getEmployeeList().getSelectedIndex());
        assertEquals(employee1, panel.getSelectedEmployee());
        assertTrue(panel.getCmdOK().isEnabled());
        verify(listProvider, times(1)).loadData();
    }

    @Test
    @DisplayName("Should search by EmployeeInfo instance and populate name text")
    void shouldSearchByEmployeeInfo() throws BasicException {
        EmployeeInfoExt employee = new EmployeeInfoExt("emp-1");
        employee.setName("Staff Member");

        @SuppressWarnings("unchecked")
        ListProvider<EmployeeInfoExt> listProvider = mock(ListProvider.class);
        when(listProvider.loadData()).thenReturn(List.of(employee));

        panel.setListProvider(listProvider);
        panel.search(employee);

        assertEquals("Staff Member", panel.getTxtName().getText());
        assertEquals(1, panel.getEmployeeList().getModel().getSize());
        assertEquals(employee, panel.getSelectedEmployee());
        assertTrue(panel.getCmdOK().isEnabled());
    }

    @Test
    @DisplayName("Should clear selection and close modal on cancel button action")
    void shouldClearSelectionAndCloseModalOnCancel() {
        EmployeeInfoExt employee = new EmployeeInfoExt("emp-1");

        DefaultListModel<EmployeeInfoExt> model = new DefaultListModel<>();
        model.addElement(employee);
        panel.getEmployeeList().setModel(model);
        panel.getEmployeeList().setSelectedIndex(0);

        PosUIModal modalContext = mock(PosUIModal.class);
        panel.setModalContext(modalContext);

        panel.getCmdCancel().doClick();

        assertNull(panel.getSelectedEmployee());
        verify(modalContext, times(1)).close();
    }

    @Test
    @DisplayName("Should set result and close modal on OK button action")
    void shouldSetResultAndCloseModalOnOk() {
        EmployeeInfoExt employee = new EmployeeInfoExt("emp-1");

        DefaultListModel<EmployeeInfoExt> model = new DefaultListModel<>();
        model.addElement(employee);
        panel.getEmployeeList().setModel(model);
        panel.getEmployeeList().setSelectedIndex(0);

        PosUIModal modalContext = mock(PosUIModal.class);
        panel.setModalContext(modalContext);

        panel.getCmdOK().doClick();

        verify(modalContext, times(1)).setResult(employee);
        verify(modalContext, times(1)).close();
    }
}
