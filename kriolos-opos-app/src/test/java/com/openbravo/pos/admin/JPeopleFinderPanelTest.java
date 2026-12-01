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
 * Headless unit tests for {@link JPeopleFinderPanel}.
 * Validates programmatic layout initialization, Rule 7.2 URN anchoring, QBF filter generation, and lifecycle.
 */
class JPeopleFinderPanelTest {

    private JPeopleFinderPanel panel;

    @BeforeEach
    void setUp() {
        panel = new JPeopleFinderPanel();
        panel.init(null);
    }

    @Test
    @DisplayName("Should initialize panel and anchor canonical Rule 7.2 URN identifiers")
    void shouldInitializeComponentsAndAnchorUrns() {
        assertEquals("kriolos:admin:people-finder-panel", panel.getName());

        assertNotNull(panel.getBtnExecute());
        assertEquals("kriolos:admin:btn-execute", panel.getBtnExecute().getName());

        assertNotNull(panel.getBtnReset());
        assertEquals("kriolos:admin:btn-reset", panel.getBtnReset().getName());

        assertNotNull(panel.getCmdOK());
        assertEquals("kriolos:admin:btn-ok", panel.getCmdOK().getName());
        assertFalse(panel.getCmdOK().isEnabled());

        assertNotNull(panel.getCmdCancel());
        assertEquals("kriolos:admin:btn-cancel", panel.getCmdCancel().getName());

        assertNotNull(panel.getPeopleList());
        assertEquals("kriolos:admin:list-people", panel.getPeopleList().getName());

        assertNotNull(panel.getTxtName());
        assertEquals("kriolos:admin:input-name", panel.getTxtName().getName());

        assertNotNull(panel.getEditorKeys());
        assertEquals("kriolos:admin:keys", panel.getEditorKeys().getName());
    }

    @Test
    @DisplayName("Should generate valid 12-parameter QBF filter array for initial default state")
    void shouldCreateFilterWithDefaultValues() throws BasicException {
        Object value = panel.createValue();
        assertNotNull(value);
        assertInstanceOf(Object[].class, value);

        Object[] filter = (Object[]) value;
        assertEquals(12, filter.length);

        // Name empty -> COMP_NONE, null
        assertEquals(QBFCompareEnum.COMP_NONE, filter[0]);
        assertNull(filter[1]);
    }

    @Test
    @DisplayName("Should generate populated QBF filter array when name filter is provided")
    void shouldCreateFilterWithPopulatedValues() throws BasicException {
        panel.getTxtName().setText("Administrator");

        Object[] filter = (Object[]) panel.createValue();
        assertNotNull(filter);
        assertEquals(12, filter.length);

        assertEquals(QBFCompareEnum.COMP_RE, filter[0]);
        assertEquals("%Administrator%", filter[1]);
    }

    @Test
    @DisplayName("Should update selection state and enable OK button when list item is selected")
    void shouldUpdateSelectionAndEnableOk() {
        PeopleInfo person = new PeopleInfo();

        DefaultListModel<PeopleInfo> model = new DefaultListModel<>();
        model.addElement(person);
        panel.getPeopleList().setModel(model);

        panel.getPeopleList().setSelectedIndex(0);

        assertEquals(person, panel.getSelectedPeople());
        assertTrue(panel.getCmdOK().isEnabled());
    }

    @Test
    @DisplayName("Should execute search from ListProvider and update selection")
    void shouldExecuteSearchWithListProvider() throws BasicException {
        PeopleInfo person1 = new PeopleInfo();
        PeopleInfo person2 = new PeopleInfo();

        @SuppressWarnings("unchecked")
        ListProvider<PeopleInfo> listProvider = mock(ListProvider.class);
        when(listProvider.loadData()).thenReturn(List.of(person1, person2));

        panel.setListProvider(listProvider);
        panel.executeSearch();

        assertEquals(2, panel.getPeopleList().getModel().getSize());
        assertEquals(0, panel.getPeopleList().getSelectedIndex());
        assertEquals(person1, panel.getSelectedPeople());
        assertTrue(panel.getCmdOK().isEnabled());
        verify(listProvider, times(1)).loadData();
    }

    @Test
    @DisplayName("Should search by PeopleInfo instance and populate name text")
    void shouldSearchByPeopleInfo() throws BasicException {
        PeopleInfo person = new PeopleInfo();
        person.setName("Manager");

        @SuppressWarnings("unchecked")
        ListProvider<PeopleInfo> listProvider = mock(ListProvider.class);
        when(listProvider.loadData()).thenReturn(List.of(person));

        panel.setListProvider(listProvider);
        panel.search(person);

        assertEquals("Manager", panel.getTxtName().getText());
        assertEquals(1, panel.getPeopleList().getModel().getSize());
        assertEquals(person, panel.getSelectedPeople());
        assertTrue(panel.getCmdOK().isEnabled());
    }

    @Test
    @DisplayName("Should clear selection and close modal on cancel button action")
    void shouldClearSelectionAndCloseModalOnCancel() {
        PeopleInfo person = new PeopleInfo();

        DefaultListModel<PeopleInfo> model = new DefaultListModel<>();
        model.addElement(person);
        panel.getPeopleList().setModel(model);
        panel.getPeopleList().setSelectedIndex(0);

        PosUIModal modalContext = mock(PosUIModal.class);
        panel.setModalContext(modalContext);

        panel.getCmdCancel().doClick();

        assertNull(panel.getSelectedPeople());
        verify(modalContext, times(1)).close();
    }

    @Test
    @DisplayName("Should set result and close modal on OK button action")
    void shouldSetResultAndCloseModalOnOk() {
        PeopleInfo person = new PeopleInfo();

        DefaultListModel<PeopleInfo> model = new DefaultListModel<>();
        model.addElement(person);
        panel.getPeopleList().setModel(model);
        panel.getPeopleList().setSelectedIndex(0);

        PosUIModal modalContext = mock(PosUIModal.class);
        panel.setModalContext(modalContext);

        panel.getCmdOK().doClick();

        verify(modalContext, times(1)).setResult(person);
        verify(modalContext, times(1)).close();
    }
}
