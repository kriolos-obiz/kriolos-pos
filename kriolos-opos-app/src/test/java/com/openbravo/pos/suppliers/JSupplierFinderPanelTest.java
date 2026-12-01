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

package com.openbravo.pos.suppliers;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.QBFCompareEnum;
import com.openbravo.data.loader.SentenceList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.swing.DefaultListModel;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Headless unit tests for {@link JSupplierFinderPanel}.
 * Validates programmatic layout initialization, Rule 7.2 URN anchoring, QBF filter generation, and lifecycle.
 */
class JSupplierFinderPanelTest {

    private JSupplierFinderPanel panel;

    @BeforeEach
    void setUp() {
        panel = new JSupplierFinderPanel();
    }

    @Test
    @DisplayName("Should initialize panel and anchor canonical Rule 7.2 URN identifiers")
    void shouldInitializeComponentsAndAnchorUrns() {
        assertEquals("kriolos:suppliers:finder-panel", panel.getName());

        assertNotNull(panel.getBtnExecute());
        assertEquals("kriolos:suppliers:btn-execute", panel.getBtnExecute().getName());

        assertNotNull(panel.getBtnReset());
        assertEquals("kriolos:suppliers:btn-reset", panel.getBtnReset().getName());

        assertNotNull(panel.getCmdOK());
        assertEquals("kriolos:suppliers:btn-ok", panel.getCmdOK().getName());
        assertFalse(panel.getCmdOK().isEnabled());

        assertNotNull(panel.getCmdCancel());
        assertEquals("kriolos:suppliers:btn-cancel", panel.getCmdCancel().getName());

        assertNotNull(panel.getSupplierList());
        assertEquals("kriolos:suppliers:list-suppliers", panel.getSupplierList().getName());

        assertNotNull(panel.getTxtTaxID());
        assertEquals("kriolos:suppliers:input-taxid", panel.getTxtTaxID().getName());

        assertNotNull(panel.getTxtSearchKey());
        assertEquals("kriolos:suppliers:input-searchkey", panel.getTxtSearchKey().getName());

        assertNotNull(panel.getTxtPostal());
        assertEquals("kriolos:suppliers:input-postal", panel.getTxtPostal().getName());

        assertNotNull(panel.getTxtName());
        assertEquals("kriolos:suppliers:input-name", panel.getTxtName().getName());

        assertNotNull(panel.getTxtPhone());
        assertEquals("kriolos:suppliers:input-phone", panel.getTxtPhone().getName());

        assertNotNull(panel.getTxtEmail());
        assertEquals("kriolos:suppliers:input-email", panel.getTxtEmail().getName());

        assertNotNull(panel.getImageViewer());
        assertEquals("kriolos:suppliers:image-viewer", panel.getImageViewer().getName());

        assertNotNull(panel.getEditorKeys());
        assertEquals("kriolos:suppliers:keys", panel.getEditorKeys().getName());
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
        panel.getTxtTaxID().setText("SUP-TAX-100");
        panel.getTxtSearchKey().setText("SUP-001");
        panel.getTxtPostal().setText("CP-7000");
        panel.getTxtName().setText("Global Logistics");
        panel.getTxtPhone().setText("+2382619999");
        panel.getTxtEmail().setText("orders@globallogistics.cv");

        Object[] filter = (Object[]) panel.createValue();
        assertNotNull(filter);
        assertEquals(12, filter.length);

        // TaxID: indices 0, 1
        assertEquals(QBFCompareEnum.COMP_RE, filter[0]);
        assertEquals("%SUP-TAX-100%", filter[1]);

        // SearchKey: indices 2, 3
        assertEquals(QBFCompareEnum.COMP_RE, filter[2]);
        assertEquals("%SUP-001%", filter[3]);

        // Name: indices 4, 5
        assertEquals(QBFCompareEnum.COMP_RE, filter[4]);
        assertEquals("%Global Logistics%", filter[5]);

        // Postal: indices 6, 7
        assertEquals(QBFCompareEnum.COMP_RE, filter[6]);
        assertEquals("%CP-7000%", filter[7]);

        // Phone: indices 8, 9
        assertEquals(QBFCompareEnum.COMP_RE, filter[8]);
        assertEquals("%+2382619999%", filter[9]);

        // Email: indices 10, 11
        assertEquals(QBFCompareEnum.COMP_RE, filter[10]);
        assertEquals("%orders@globallogistics.cv%", filter[11]);
    }

    @Test
    @DisplayName("Should reset all input fields when resetKey() is invoked")
    void shouldResetFieldsOnResetKey() {
        panel.getTxtTaxID().setText("TAX-SUP");
        panel.getTxtSearchKey().setText("KEY-SUP");
        panel.getTxtPostal().setText("POSTAL-SUP");
        panel.getTxtName().setText("NAME-SUP");
        panel.getTxtPhone().setText("PHONE-SUP");
        panel.getTxtEmail().setText("EMAIL-SUP");

        panel.resetKey();

        assertEquals("", panel.getTxtTaxID().getText());
        assertEquals("", panel.getTxtSearchKey().getText());
        assertEquals("", panel.getTxtPostal().getText());
        assertEquals("", panel.getTxtName().getText());
        assertEquals("", panel.getTxtPhone().getText());
        assertEquals("", panel.getTxtEmail().getText());
        assertEquals(0, panel.getSupplierList().getModel().getSize());
    }

    @Test
    @DisplayName("Should populate fields when search(SupplierInfo) is called with an active supplier")
    void shouldPopulateFieldsFromSupplierOnSearch() {
        SupplierInfo supplier = new SupplierInfo("sup-id-100");
        supplier.setTaxid("CV-SUP-888");
        supplier.setSearchkey("BEVERAGES-01");
        supplier.setName("Atlantic Beverages Ltd");
        supplier.setPostal("CP-2000");
        supplier.setPhone("2620000");
        supplier.setEmail("sales@atlantic.cv");

        panel.search(supplier);

        assertEquals("CV-SUP-888", panel.getTxtTaxID().getText());
        assertEquals("BEVERAGES-01", panel.getTxtSearchKey().getText());
        assertEquals("Atlantic Beverages Ltd", panel.getTxtName().getText());
        assertEquals("CP-2000", panel.getTxtPostal().getText());
        assertEquals("2620000", panel.getTxtPhone().getText());
        assertEquals("sales@atlantic.cv", panel.getTxtEmail().getText());
    }

    @Test
    @DisplayName("Should clear fields when search() is called with null or supplier with empty name")
    void shouldClearFieldsWhenSearchingNullOrEmptySupplier() {
        panel.getTxtName().setText("Temporary");
        panel.search(null);
        assertEquals("", panel.getTxtName().getText());

        panel.getTxtName().setText("Temporary");
        SupplierInfo supplierEmpty = new SupplierInfo("id");
        supplierEmpty.setName("");
        panel.search(supplierEmpty);
        assertEquals("", panel.getTxtName().getText());
    }

    @Test
    @DisplayName("Should enable OK button and update return supplier when list item is selected")
    void shouldUpdateSelectionStateOnListSelection() {
        SupplierInfo supplier = new SupplierInfo("sup-1");
        supplier.setName("Selected Supplier");

        DefaultListModel<SupplierInfo> model = new DefaultListModel<>();
        model.addElement(supplier);
        panel.getSupplierList().setModel(model);

        panel.getSupplierList().setSelectedIndex(0);

        assertEquals(supplier, panel.getSelectedSupplier());
        assertTrue(panel.getCmdOK().isEnabled());
    }

    @Test
    @DisplayName("Should instantiate with SupplierService dependency without throwing exception")
    @SuppressWarnings("unchecked")
    void shouldConstructWithSupplierService() {
        SupplierService supplierService = mock(SupplierService.class);
        SentenceList<SupplierInfo> sentenceList = mock(SentenceList.class);
        when(supplierService.getSupplierList()).thenReturn(sentenceList);

        JSupplierFinderPanel servicePanel = new JSupplierFinderPanel(supplierService);

        assertNotNull(servicePanel);
        assertEquals("kriolos:suppliers:finder-panel", servicePanel.getName());
        verify(supplierService, times(1)).getSupplierList();
    }
}
