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

package com.openbravo.pos.customers;

import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.modal.PosUIModal;
import com.openbravo.data.loader.SentenceExec;
import com.openbravo.data.loader.TableDefinition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.BorderLayout;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Headless unit tests for {@link JNewCustomerPanel}.
 * Validates programmatic Swing layout initialization, Rule 7.2 URN anchoring, and modal lifecycle.
 */
class JNewCustomerPanelTest {

    private JNewCustomerPanel panel;

    @BeforeEach
    void setUp() {
        panel = new JNewCustomerPanel();
    }

    @Test
    @DisplayName("Should initialize programmatic layout and anchor canonical Rule 7.2 URN identifiers")
    void shouldInitializeComponentsAndAnchorUrns() {
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals("kriolos:customers:new-customer-panel", panel.getName());

        assertNotNull(panel.getFormPanel());
        assertEquals("kriolos:customers:new-customer-form-container", panel.getFormPanel().getName());
        assertInstanceOf(BorderLayout.class, panel.getFormPanel().getLayout());

        assertNotNull(panel.getBtnOK());
        assertEquals("kriolos:customers:btn-ok", panel.getBtnOK().getName());
        assertTrue(panel.getBtnOK().isEnabled());

        assertNotNull(panel.getBtnCancel());
        assertEquals("kriolos:customers:btn-cancel", panel.getBtnCancel().getName());
    }

    @Test
    @DisplayName("Should return null from createValue when CustomersView is not initialized")
    void shouldReturnNullCreateValueWithoutView() throws BasicException {
        assertNull(panel.createValue());
        assertNull(panel.getSelectedCustomer());
    }

    @Test
    @DisplayName("Should clear selection and close modal on cancel button action")
    void shouldClearSelectionAndCloseModalOnCancel() {
        PosUIModal modalContext = mock(PosUIModal.class);
        panel.setModalContext(modalContext);

        panel.getBtnCancel().doClick();

        assertNull(panel.getSelectedCustomer());
        verify(modalContext, times(1)).close();
    }

    @Test
    @DisplayName("Should insert customer, set modal result, and close modal on OK button action")
    @SuppressWarnings("unchecked")
    void shouldSaveCustomerAndCloseModalOnOk() throws BasicException {
        CustomerInfoExt draft = new CustomerInfoExt("cust-123");
        CustomerInfoExt saved = new CustomerInfoExt("cust-123");

        CustomersView customersView = mock(CustomersView.class);
        when(customersView.createValue()).thenReturn(draft);

        SentenceExec insertSentence = mock(SentenceExec.class);
        when(insertSentence.exec(draft)).thenReturn(1);

        TableDefinition<CustomerInfoExt> tableCustomers = mock(TableDefinition.class);
        when(tableCustomers.getInsertSentence()).thenReturn(insertSentence);

        CustomerService customerService = mock(CustomerService.class);
        when(customerService.getTableCustomers()).thenReturn(tableCustomers);
        when(customerService.findCustomerInfoExtById("cust-123")).thenReturn(saved);

        PosUIModal modalContext = mock(PosUIModal.class);

        panel.setCustomersView(customersView);
        panel.setCustomerService(customerService);
        panel.setModalContext(modalContext);

        panel.getBtnOK().doClick();

        assertSame(saved, panel.getSelectedCustomer());
        verify(insertSentence, times(1)).exec(draft);
        verify(modalContext, times(1)).setResult(saved);
        verify(modalContext, times(1)).close();
    }
}
