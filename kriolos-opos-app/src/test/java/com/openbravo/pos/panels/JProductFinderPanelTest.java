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
import com.openbravo.data.user.ListProvider;
import com.openbravo.pos.ticket.ProductInfoExt;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.swing.DefaultListModel;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Headless unit tests for {@link JProductFinderPanel}.
 * Validates programmatic layout initialization, Rule 7.2 URN anchoring, list selection state, and lifecycle.
 */
class JProductFinderPanelTest {

    private JProductFinderPanel panel;

    @BeforeEach
    void setUp() {
        panel = new JProductFinderPanel();
    }

    @Test
    @DisplayName("Should initialize panel and anchor canonical Rule 7.2 URN identifiers")
    void shouldInitializeComponentsAndAnchorUrns() {
        assertEquals("kriolos:products:finder-panel", panel.getName());

        assertNotNull(panel.getBtnExecute());
        assertEquals("kriolos:products:btn-execute", panel.getBtnExecute().getName());

        assertNotNull(panel.getCmdOK());
        assertEquals("kriolos:products:btn-ok", panel.getCmdOK().getName());
        assertFalse(panel.getCmdOK().isEnabled());

        assertNotNull(panel.getCmdCancel());
        assertEquals("kriolos:products:btn-cancel", panel.getCmdCancel().getName());

        assertNotNull(panel.getProductList());
        assertEquals("kriolos:products:list-products", panel.getProductList().getName());

        assertNotNull(panel.getEditorKeys());
        assertEquals("kriolos:products:keys", panel.getEditorKeys().getName());

        assertNotNull(panel.getImageViewer());
        assertEquals("kriolos:products:image-viewer", panel.getImageViewer().getName());

        assertNotNull(panel.getProductSelectPanel());
        assertEquals("kriolos:products:filter-container", panel.getProductSelectPanel().getName());
    }

    @Test
    @DisplayName("Should enable OK button and update selected product when list item is selected")
    void shouldUpdateSelectionAndReturnProductWhenProductSelected() {
        ProductInfoExt product = new ProductInfoExt();
        product.setID("prod-001");
        product.setName("Espresso Roast 1kg");

        DefaultListModel<ProductInfoExt> model = new DefaultListModel<>();
        model.addElement(product);
        panel.getProductList().setModel(model);

        panel.getProductList().setSelectedIndex(0);

        assertEquals(product, panel.getSelectedProduct());
        assertTrue(panel.getCmdOK().isEnabled());
    }

    @Test
    @DisplayName("Should execute search and populate product list from ListProvider")
    void shouldExecuteSearchWithListProvider() throws BasicException {
        ProductInfoExt product1 = new ProductInfoExt();
        product1.setID("prod-1");
        product1.setName("Product One");

        ProductInfoExt product2 = new ProductInfoExt();
        product2.setID("prod-2");
        product2.setName("Product Two");

        @SuppressWarnings("unchecked")
        ListProvider<ProductInfoExt> listProvider = mock(ListProvider.class);
        when(listProvider.loadData()).thenReturn(List.of(product1, product2));

        panel.setListProvider(listProvider);
        panel.executeSearch();

        assertEquals(2, panel.getProductList().getModel().getSize());
        assertEquals(0, panel.getProductList().getSelectedIndex());
        assertEquals(product1, panel.getSelectedProduct());
        assertTrue(panel.getCmdOK().isEnabled());
        verify(listProvider, times(1)).loadData();
    }

    @Test
    @DisplayName("Should clear selection and close modal on cancel button action")
    void shouldClearSelectionAndCloseModalOnCancel() {
        ProductInfoExt product = new ProductInfoExt();
        product.setID("prod-cancel");
        product.setName("Product Cancel Test");

        DefaultListModel<ProductInfoExt> model = new DefaultListModel<>();
        model.addElement(product);
        panel.getProductList().setModel(model);
        panel.getProductList().setSelectedIndex(0);

        PosUIModal modalContext = mock(PosUIModal.class);
        panel.setModalContext(modalContext);

        panel.getCmdCancel().doClick();

        assertNull(panel.getSelectedProduct());
        verify(modalContext, times(1)).close();
    }

    @Test
    @DisplayName("Should pass selected product to modal result and close on OK button action")
    void shouldSetResultAndCloseModalOnOk() {
        ProductInfoExt product = new ProductInfoExt();
        product.setID("prod-ok");
        product.setName("Product OK Test");

        DefaultListModel<ProductInfoExt> model = new DefaultListModel<>();
        model.addElement(product);
        panel.getProductList().setModel(model);
        panel.getProductList().setSelectedIndex(0);

        PosUIModal modalContext = mock(PosUIModal.class);
        panel.setModalContext(modalContext);

        panel.getCmdOK().doClick();

        assertEquals(product, panel.getSelectedProduct());
        verify(modalContext, times(1)).setResult(product);
        verify(modalContext, times(1)).close();
    }
}
