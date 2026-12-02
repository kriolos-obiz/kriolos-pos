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
import com.openbravo.data.loader.QBFCompareEnum;
import com.openbravo.data.loader.SentenceList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.swing.DefaultListModel;
import java.awt.GraphicsEnvironment;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.Mockito.*;

/**
 * Headless unit tests for {@link JCustomerFinderPanel}.
 * Validates programmatic layout initialization, URN anchoring, QBF filter generation, and lifecycle.
 */
class JCustomerFinderPanelTest {

    private JCustomerFinderPanel panel;

    @BeforeEach
    void setUp() {
        panel = new JCustomerFinderPanel();
    }

    @Test
    @DisplayName("Should initialize panel and anchor canonical Rule 7.2 URN identifiers")
    void shouldInitializeComponentsAndAnchorUrns() {
        assertEquals("kriolos:customers:finder-panel", panel.getName());

        assertNotNull(panel.getBtnExecute());
        assertEquals("kriolos:customers:btn-execute", panel.getBtnExecute().getName());

        assertNotNull(panel.getBtnReset());
        assertEquals("kriolos:customers:btn-reset", panel.getBtnReset().getName());

        assertNotNull(panel.getCmdOK());
        assertEquals("kriolos:customers:btn-ok", panel.getCmdOK().getName());
        assertFalse(panel.getCmdOK().isEnabled());

        assertNotNull(panel.getCmdCancel());
        assertEquals("kriolos:customers:btn-cancel", panel.getCmdCancel().getName());

        assertNotNull(panel.getCustomerList());
        assertEquals("kriolos:customers:list-customers", panel.getCustomerList().getName());

        assertNotNull(panel.getTxtTaxID());
        assertEquals("kriolos:customers:input-taxid", panel.getTxtTaxID().getName());

        assertNotNull(panel.getTxtSearchKey());
        assertEquals("kriolos:customers:input-searchkey", panel.getTxtSearchKey().getName());

        assertNotNull(panel.getTxtPostal());
        assertEquals("kriolos:customers:input-postal", panel.getTxtPostal().getName());

        assertNotNull(panel.getTxtName());
        assertEquals("kriolos:customers:input-name", panel.getTxtName().getName());

        assertNotNull(panel.getTxtPhone());
        assertEquals("kriolos:customers:input-phone", panel.getTxtPhone().getName());

        assertNotNull(panel.getTxtEmail());
        assertEquals("kriolos:customers:input-email", panel.getTxtEmail().getName());

        assertNotNull(panel.getImageViewer());
        assertEquals("kriolos:customers:image-viewer", panel.getImageViewer().getName());

        assertNotNull(panel.getEditorKeys());
        assertEquals("kriolos:customers:keys", panel.getEditorKeys().getName());
    }

    @Test
    @DisplayName("Should generate COMP_NONE QBF filter parameters when input fields are empty")
    void shouldCreateFilterWithEmptyValues() throws BasicException {
        Object value = panel.createValue();
        assertNotNull(value);
        assertInstanceOf(Object[].class, value);

        Object[] filter = (Object[]) value;
        assertEquals(12, filter.length);

        for (int i = 0; i < 12; i += 2) {
            assertEquals(QBFCompareEnum.COMP_NONE, filter[i], "Filter comparison operator at " + i + " must be COMP_NONE");
            assertNull(filter[i + 1], "Filter comparison value at " + (i + 1) + " must be null");
        }
    }

    @Test
    @DisplayName("Should generate COMP_RE QBF filter parameters with wildcards when input fields are populated")
    void shouldCreateFilterWithPopulatedValues() throws BasicException {
        panel.getTxtTaxID().setText("123456789");
        panel.getTxtSearchKey().setText("CUST-001");
        panel.getTxtPostal().setText("CP-7000");
        panel.getTxtName().setText("John Doe");
        panel.getTxtPhone().setText("+2389991234");
        panel.getTxtEmail().setText("john@example.com");

        Object[] filter = (Object[]) panel.createValue();
        assertNotNull(filter);
        assertEquals(12, filter.length);

        // TaxID: indices 0, 1
        assertEquals(QBFCompareEnum.COMP_RE, filter[0]);
        assertEquals("%123456789%", filter[1]);

        // SearchKey: indices 2, 3
        assertEquals(QBFCompareEnum.COMP_RE, filter[2]);
        assertEquals("%CUST-001%", filter[3]);

        // Name: indices 4, 5
        assertEquals(QBFCompareEnum.COMP_RE, filter[4]);
        assertEquals("%John Doe%", filter[5]);

        // Postal: indices 6, 7
        assertEquals(QBFCompareEnum.COMP_RE, filter[6]);
        assertEquals("%CP-7000%", filter[7]);

        // Phone: indices 8, 9
        assertEquals(QBFCompareEnum.COMP_RE, filter[8]);
        assertEquals("%+2389991234%", filter[9]);

        // Email: indices 10, 11
        assertEquals(QBFCompareEnum.COMP_RE, filter[10]);
        assertEquals("%john@example.com%", filter[11]);
    }

    @Test
    @DisplayName("Should reset all input fields when resetKey() is invoked")
    void shouldResetFieldsOnResetKey() {
        panel.getTxtTaxID().setText("TAX-999");
        panel.getTxtSearchKey().setText("KEY-999");
        panel.getTxtPostal().setText("POSTAL-999");
        panel.getTxtName().setText("NAME-999");
        panel.getTxtPhone().setText("PHONE-999");
        panel.getTxtEmail().setText("EMAIL-999");

        panel.resetKey();

        assertEquals("", panel.getTxtTaxID().getText());
        assertEquals("", panel.getTxtSearchKey().getText());
        assertEquals("", panel.getTxtPostal().getText());
        assertEquals("", panel.getTxtName().getText());
        assertEquals("", panel.getTxtPhone().getText());
        assertEquals("", panel.getTxtEmail().getText());
        assertEquals(0, panel.getCustomerList().getModel().getSize());
    }

    @Test
    @DisplayName("Should populate fields when search(CustomerInfo) is called with an active customer")
    void shouldPopulateFieldsFromCustomerOnSearch() {
        CustomerInfo customer = new CustomerInfo("cust-id-100");
        customer.setTaxid("CV-12345");
        customer.setSearchkey("ACME-01");
        customer.setName("Acme Corporation");
        customer.setPostal("CP-1000");
        customer.setPhone("2610000");
        customer.setEmail("info@acme.cv");

        panel.search(customer);

        assertEquals("CV-12345", panel.getTxtTaxID().getText());
        assertEquals("ACME-01", panel.getTxtSearchKey().getText());
        assertEquals("Acme Corporation", panel.getTxtName().getText());
        assertEquals("CP-1000", panel.getTxtPostal().getText());
        assertEquals("2610000", panel.getTxtPhone().getText());
        assertEquals("info@acme.cv", panel.getTxtEmail().getText());
    }

    @Test
    @DisplayName("Should clear fields when search() is called with null or customer with empty name")
    void shouldClearFieldsWhenSearchingNullOrEmptyCustomer() {
        panel.getTxtName().setText("Temporary");
        panel.search(null);
        assertEquals("", panel.getTxtName().getText());

        panel.getTxtName().setText("Temporary");
        CustomerInfo customerEmpty = new CustomerInfo("id");
        customerEmpty.setName("");
        panel.search(customerEmpty);
        assertEquals("", panel.getTxtName().getText());
    }

    @Test
    @DisplayName("Should enable OK button and update return customer when list item is selected")
    void shouldUpdateSelectionStateOnListSelection() {
        CustomerInfo customer = new CustomerInfo("cust-1");
        customer.setName("Selected Customer");

        DefaultListModel<CustomerInfo> model = new DefaultListModel<>();
        model.addElement(customer);
        panel.getCustomerList().setModel(model);

        panel.getCustomerList().setSelectedIndex(0);

        assertEquals(customer, panel.getSelectedCustomer());
        assertTrue(panel.getCmdOK().isEnabled());
    }

    @Test
    @DisplayName("Should instantiate with CustomerService dependency without throwing exception")
    @SuppressWarnings({"unchecked", "deprecation"})
    void shouldConstructWithCustomerService() {
        CustomerService customerService = mock(CustomerService.class);
        SentenceList<CustomerInfo> sentenceList = mock(SentenceList.class);
        when(customerService.getCustomerList()).thenReturn(sentenceList);

        JCustomerFinderPanel servicePanel = new JCustomerFinderPanel(customerService);

        assertNotNull(servicePanel);
        assertEquals("kriolos:customers:finder-panel", servicePanel.getName());
        verify(customerService, times(1)).getCustomerList();
    }
}
