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

package com.openbravo.pos.businesspartner;

import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.modal.PosUIModal;
import com.openbravo.data.loader.QBFCompareEnum;
import com.openbravo.data.user.ListProvider;
import com.openbravo.pos.customers.CustomerInfo;
import com.openbravo.pos.customers.CustomerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.swing.DefaultListModel;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Headless unit tests for {@link JBusinessPartnerFinderPanel}.
 * Validates programmatic layout initialization, Rule 7.2 URN anchoring, QBF filter generation, and lifecycle.
 */
class JBusinessPartnerFinderPanelTest {

    private JBusinessPartnerFinderPanel panel;

    @BeforeEach
    void setUp() {
        panel = new JBusinessPartnerFinderPanel();
        panel.init((CustomerService) null);
    }

    @Test
    @DisplayName("Should initialize panel and anchor canonical Rule 7.2 URN identifiers")
    void shouldInitializeComponentsAndAnchorUrns() {
        assertEquals("kriolos:bp:finder-panel", panel.getName());

        assertNotNull(panel.getBtnExecute());
        assertEquals("kriolos:bp:btn-execute", panel.getBtnExecute().getName());

        assertNotNull(panel.getBtnReset());
        assertEquals("kriolos:bp:btn-reset", panel.getBtnReset().getName());

        assertNotNull(panel.getCmdOK());
        assertEquals("kriolos:bp:btn-ok", panel.getCmdOK().getName());
        assertFalse(panel.getCmdOK().isEnabled());

        assertNotNull(panel.getCmdCancel());
        assertEquals("kriolos:bp:btn-cancel", panel.getCmdCancel().getName());

        assertNotNull(panel.getBPartnerList());
        assertEquals("kriolos:bp:list-partners", panel.getBPartnerList().getName());

        assertNotNull(panel.getTxtTaxID());
        assertEquals("kriolos:bp:input-taxid", panel.getTxtTaxID().getName());

        assertNotNull(panel.getTxtSearchKey());
        assertEquals("kriolos:bp:input-searchkey", panel.getTxtSearchKey().getName());

        assertNotNull(panel.getTxtName());
        assertEquals("kriolos:bp:input-name", panel.getTxtName().getName());

        assertNotNull(panel.getTxtPostal());
        assertEquals("kriolos:bp:input-postal", panel.getTxtPostal().getName());

        assertNotNull(panel.getTxtPhone());
        assertEquals("kriolos:bp:input-phone", panel.getTxtPhone().getName());

        assertNotNull(panel.getTxtEmail());
        assertEquals("kriolos:bp:input-email", panel.getTxtEmail().getName());

        assertNotNull(panel.getEditorKeys());
        assertEquals("kriolos:bp:keys", panel.getEditorKeys().getName());
    }

    @Test
    @DisplayName("Should generate valid 12-parameter QBF filter array for initial default state")
    void shouldCreateFilterWithDefaultValues() throws BasicException {
        Object value = panel.createValue();
        assertNotNull(value);
        assertInstanceOf(Object[].class, value);

        Object[] filter = (Object[]) value;
        assertEquals(12, filter.length);

        // TaxID empty -> COMP_NONE
        assertEquals(QBFCompareEnum.COMP_NONE, filter[0]);
        assertNull(filter[1]);

        // SearchKey empty -> COMP_NONE
        assertEquals(QBFCompareEnum.COMP_NONE, filter[2]);
        assertNull(filter[3]);

        // Name empty -> COMP_NONE
        assertEquals(QBFCompareEnum.COMP_NONE, filter[4]);
        assertNull(filter[5]);

        // Postal empty -> COMP_NONE
        assertEquals(QBFCompareEnum.COMP_NONE, filter[6]);
        assertNull(filter[7]);

        // Phone empty -> COMP_NONE
        assertEquals(QBFCompareEnum.COMP_NONE, filter[8]);
        assertNull(filter[9]);

        // Email empty -> COMP_NONE
        assertEquals(QBFCompareEnum.COMP_NONE, filter[10]);
        assertNull(filter[11]);
    }

    @Test
    @DisplayName("Should generate populated QBF filter array when filter fields are populated")
    void shouldCreateFilterWithPopulatedValues() throws BasicException {
        panel.getTxtTaxID().setText("123456789");
        panel.getTxtSearchKey().setText("ACME");
        panel.getTxtName().setText("Acme Corporation");
        panel.getTxtPostal().setText("10001");
        panel.getTxtPhone().setText("+1-555-0199");
        panel.getTxtEmail().setText("contact@acme.com");

        Object[] filter = (Object[]) panel.createValue();
        assertNotNull(filter);
        assertEquals(12, filter.length);

        assertEquals(QBFCompareEnum.COMP_RE, filter[0]);
        assertEquals("%123456789%", filter[1]);

        assertEquals(QBFCompareEnum.COMP_RE, filter[2]);
        assertEquals("%ACME%", filter[3]);

        assertEquals(QBFCompareEnum.COMP_RE, filter[4]);
        assertEquals("%Acme Corporation%", filter[5]);

        assertEquals(QBFCompareEnum.COMP_RE, filter[6]);
        assertEquals("%10001%", filter[7]);

        assertEquals(QBFCompareEnum.COMP_RE, filter[8]);
        assertEquals("%+1-555-0199%", filter[9]);

        assertEquals(QBFCompareEnum.COMP_RE, filter[10]);
        assertEquals("%contact@acme.com%", filter[11]);
    }

    @Test
    @DisplayName("Should update selection state and enable OK button when list item is selected")
    void shouldUpdateSelectionAndEnableOk() {
        CustomerInfo partner = new CustomerInfo("partner-1");

        DefaultListModel<CustomerInfo> model = new DefaultListModel<>();
        model.addElement(partner);
        panel.getBPartnerList().setModel(model);

        panel.getBPartnerList().setSelectedIndex(0);

        assertEquals(partner, panel.getSelectedCustomer());
        assertTrue(panel.getCmdOK().isEnabled());
    }

    @Test
    @DisplayName("Should execute search from ListProvider and update selection")
    void shouldExecuteSearchWithListProvider() throws BasicException {
        CustomerInfo partner1 = new CustomerInfo("partner-1");
        CustomerInfo partner2 = new CustomerInfo("partner-2");

        @SuppressWarnings("unchecked")
        ListProvider<CustomerInfo> listProvider = mock(ListProvider.class);
        when(listProvider.loadData()).thenReturn(List.of(partner1, partner2));

        panel.setListProvider(listProvider);
        panel.executeSearch();

        assertEquals(2, panel.getBPartnerList().getModel().getSize());
        assertEquals(0, panel.getBPartnerList().getSelectedIndex());
        assertEquals(partner1, panel.getSelectedCustomer());
        assertTrue(panel.getCmdOK().isEnabled());
        verify(listProvider, times(1)).loadData();
    }

    @Test
    @DisplayName("Should search by BusinessPartner instance and populate fields")
    void shouldSearchByBusinessPartner() throws BasicException {
        CustomerInfo partner = new CustomerInfo("partner-1");
        partner.setTaxid("TAX-999");
        partner.setSearchkey("SK-999");
        partner.setName("Global Partners");
        partner.setPostal("75001");
        partner.setPhone("+33-1-0000");
        partner.setEmail("info@global.org");

        @SuppressWarnings("unchecked")
        ListProvider<CustomerInfo> listProvider = mock(ListProvider.class);
        when(listProvider.loadData()).thenReturn(List.of(partner));

        panel.setListProvider(listProvider);
        panel.search(partner);

        assertEquals("TAX-999", panel.getTxtTaxID().getText());
        assertEquals("SK-999", panel.getTxtSearchKey().getText());
        assertEquals("Global Partners", panel.getTxtName().getText());
        assertEquals("75001", panel.getTxtPostal().getText());
        assertEquals("+33-1-0000", panel.getTxtPhone().getText());
        assertEquals("info@global.org", panel.getTxtEmail().getText());
        assertEquals(1, panel.getBPartnerList().getModel().getSize());
        assertEquals(partner, panel.getSelectedCustomer());
        assertTrue(panel.getCmdOK().isEnabled());
    }

    @Test
    @DisplayName("Should clear selection and close modal on cancel button action")
    void shouldClearSelectionAndCloseModalOnCancel() {
        CustomerInfo partner = new CustomerInfo("partner-1");

        DefaultListModel<CustomerInfo> model = new DefaultListModel<>();
        model.addElement(partner);
        panel.getBPartnerList().setModel(model);
        panel.getBPartnerList().setSelectedIndex(0);

        PosUIModal modalContext = mock(PosUIModal.class);
        panel.setModalContext(modalContext);

        panel.getCmdCancel().doClick();

        assertNull(panel.getSelectedCustomer());
        verify(modalContext, times(1)).close();
    }

    @Test
    @DisplayName("Should set result and close modal on OK button action")
    void shouldSetResultAndCloseModalOnOk() {
        CustomerInfo partner = new CustomerInfo("partner-1");

        DefaultListModel<CustomerInfo> model = new DefaultListModel<>();
        model.addElement(partner);
        panel.getBPartnerList().setModel(model);
        panel.getBPartnerList().setSelectedIndex(0);

        PosUIModal modalContext = mock(PosUIModal.class);
        panel.setModalContext(modalContext);

        panel.getCmdOK().doClick();

        verify(modalContext, times(1)).setResult(partner);
        verify(modalContext, times(1)).close();
    }
}
