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

import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.modal.PosUIModal;
import com.openbravo.data.loader.QBFCompareEnum;
import com.openbravo.data.user.ListProvider;
import com.openbravo.pos.customers.CustomerService;
import com.openbravo.pos.ticket.FindTicketsInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.swing.DefaultListModel;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Headless unit tests for {@link JTicketsFinderPanel}.
 * Validates programmatic layout initialization, Rule 7.2 URN anchoring, QBF filter generation, and lifecycle.
 */
class JTicketsFinderPanelTest {

    private JTicketsFinderPanel panel;

    @BeforeEach
    void setUp() {
        panel = new JTicketsFinderPanel();
        panel.init(null, null, (CustomerService) null);
    }

    @Test
    @DisplayName("Should initialize panel and anchor canonical Rule 7.2 URN identifiers")
    void shouldInitializeComponentsAndAnchorUrns() {
        assertEquals("kriolos:tickets:finder-panel", panel.getName());

        assertNotNull(panel.getBtnExecute());
        assertEquals("kriolos:tickets:btn-execute", panel.getBtnExecute().getName());

        assertNotNull(panel.getBtnReset());
        assertEquals("kriolos:tickets:btn-reset", panel.getBtnReset().getName());

        assertNotNull(panel.getCmdOK());
        assertEquals("kriolos:tickets:btn-ok", panel.getCmdOK().getName());
        assertFalse(panel.getCmdOK().isEnabled());

        assertNotNull(panel.getCmdCancel());
        assertEquals("kriolos:tickets:btn-cancel", panel.getCmdCancel().getName());

        assertNotNull(panel.getTicketList());
        assertEquals("kriolos:tickets:list-tickets", panel.getTicketList().getName());

        assertNotNull(panel.getTxtTicketID());
        assertEquals("kriolos:tickets:input-ticketid", panel.getTxtTicketID().getName());

        assertNotNull(panel.getComboTicket());
        assertEquals("kriolos:tickets:combo-ticket-type", panel.getComboTicket().getName());

        assertNotNull(panel.getTxtStartDate());
        assertEquals("kriolos:tickets:input-start-date", panel.getTxtStartDate().getName());

        assertNotNull(panel.getBtnDateStart());
        assertEquals("kriolos:tickets:btn-start-date", panel.getBtnDateStart().getName());

        assertNotNull(panel.getTxtEndDate());
        assertEquals("kriolos:tickets:input-end-date", panel.getTxtEndDate().getName());

        assertNotNull(panel.getBtnDateEnd());
        assertEquals("kriolos:tickets:btn-end-date", panel.getBtnDateEnd().getName());

        assertNotNull(panel.getTxtCustomer());
        assertEquals("kriolos:tickets:input-customer", panel.getTxtCustomer().getName());

        assertNotNull(panel.getBtnCustomer());
        assertEquals("kriolos:tickets:btn-customer", panel.getBtnCustomer().getName());

        assertNotNull(panel.getComboUser());
        assertEquals("kriolos:tickets:combo-user", panel.getComboUser().getName());

        assertNotNull(panel.getComboMoney());
        assertEquals("kriolos:tickets:combo-money", panel.getComboMoney().getName());

        assertNotNull(panel.getTxtMoney());
        assertEquals("kriolos:tickets:input-money", panel.getTxtMoney().getName());

        assertNotNull(panel.getEditorKeys());
        assertEquals("kriolos:tickets:keys", panel.getEditorKeys().getName());

        assertNotNull(panel.getLblTicketCount());
        assertEquals("kriolos:tickets:lbl-count", panel.getLblTicketCount().getName());

        assertNotNull(panel.getLblReturnCount());
        assertEquals("kriolos:tickets:lbl-return-count", panel.getLblReturnCount().getName());
    }

    @Test
    @DisplayName("Should generate valid 14-parameter QBF filter array for initial default state")
    void shouldCreateFilterWithDefaultValues() throws BasicException {
        Object value = panel.createValue();
        assertNotNull(value);
        assertInstanceOf(Object[].class, value);

        Object[] filter = (Object[]) value;
        assertEquals(14, filter.length);

        // Ticket ID: empty -> COMP_NONE
        assertEquals(QBFCompareEnum.COMP_NONE, filter[0]);
        assertNull(filter[1]);

        // Ticket Type: default index 0 (Sales) -> COMP_EQUALS, 0
        assertEquals(QBFCompareEnum.COMP_EQUALS, filter[2]);
        assertEquals(0, filter[3]);

        // Money: empty -> COMP_NONE
        assertEquals(QBFCompareEnum.COMP_NONE, filter[4]);
        assertNull(filter[5]);

        // Customer: empty -> COMP_NONE
        assertEquals(QBFCompareEnum.COMP_NONE, filter[12]);
        assertNull(filter[13]);
    }

    @Test
    @DisplayName("Should generate populated QBF filter array with ticket ID, refund type, and customer")
    void shouldCreateFilterWithPopulatedValues() throws BasicException {
        panel.getTxtTicketID().setValueInteger(10025);
        panel.getComboTicket().setSelectedIndex(1); // Refunds (value 1)
        panel.getTxtCustomer().setText("Retail Client");

        Object[] filter = (Object[]) panel.createValue();
        assertNotNull(filter);
        assertEquals(14, filter.length);

        // Ticket ID: indices 0, 1
        assertEquals(QBFCompareEnum.COMP_EQUALS, filter[0]);
        assertEquals(10025, filter[1]);

        // Ticket Type: indices 2, 3
        assertEquals(QBFCompareEnum.COMP_EQUALS, filter[2]);
        assertEquals(1, filter[3]);

        // Customer: indices 12, 13
        assertEquals(QBFCompareEnum.COMP_RE, filter[12]);
        assertEquals("%Retail Client%", filter[13]);
    }

    @Test
    @DisplayName("Should update selection state and enable OK button when list item is selected")
    void shouldUpdateSelectionAndEnableOk() {
        FindTicketsInfo ticket = new FindTicketsInfo();

        DefaultListModel<FindTicketsInfo> model = new DefaultListModel<>();
        model.addElement(ticket);
        panel.getTicketList().setModel(model);

        panel.getTicketList().setSelectedIndex(0);

        assertEquals(ticket, panel.getSelectedTicket());
        assertTrue(panel.getCmdOK().isEnabled());
    }

    @Test
    @DisplayName("Should execute search from ListProvider and update results count")
    void shouldExecuteSearchWithListProvider() throws BasicException {
        FindTicketsInfo ticket1 = new FindTicketsInfo();
        FindTicketsInfo ticket2 = new FindTicketsInfo();

        @SuppressWarnings("unchecked")
        ListProvider<FindTicketsInfo> listProvider = mock(ListProvider.class);
        when(listProvider.loadData()).thenReturn(List.of(ticket1, ticket2));

        panel.setListProvider(listProvider);
        panel.executeSearch();

        assertEquals(2, panel.getTicketList().getModel().getSize());
        assertEquals(0, panel.getTicketList().getSelectedIndex());
        assertEquals(ticket1, panel.getSelectedTicket());
        assertTrue(panel.getCmdOK().isEnabled());
        assertTrue(panel.getLblTicketCount().isVisible());
        assertEquals("2", panel.getLblTicketCount().getText());
        verify(listProvider, times(1)).loadData();
    }

    @Test
    @DisplayName("Should clear selection and close modal on cancel button action")
    void shouldClearSelectionAndCloseModalOnCancel() {
        FindTicketsInfo ticket = new FindTicketsInfo();

        DefaultListModel<FindTicketsInfo> model = new DefaultListModel<>();
        model.addElement(ticket);
        panel.getTicketList().setModel(model);
        panel.getTicketList().setSelectedIndex(0);

        PosUIModal modalContext = mock(PosUIModal.class);
        panel.setModalContext(modalContext);

        panel.getCmdCancel().doClick();

        assertNull(panel.getSelectedTicket());
        verify(modalContext, times(1)).close();
    }

    @Test
    @DisplayName("Should pass selected ticket to modal result and close on OK button action")
    void shouldSetResultAndCloseModalOnOk() {
        FindTicketsInfo ticket = new FindTicketsInfo();

        DefaultListModel<FindTicketsInfo> model = new DefaultListModel<>();
        model.addElement(ticket);
        panel.getTicketList().setModel(model);
        panel.getTicketList().setSelectedIndex(0);

        PosUIModal modalContext = mock(PosUIModal.class);
        panel.setModalContext(modalContext);

        panel.getCmdOK().doClick();

        assertEquals(ticket, panel.getSelectedTicket());
        verify(modalContext, times(1)).setResult(ticket);
        verify(modalContext, times(1)).close();
    }
}
