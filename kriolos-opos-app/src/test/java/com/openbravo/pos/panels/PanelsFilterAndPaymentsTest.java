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
import com.openbravo.data.user.DirtyManager;
import com.openbravo.pos.catalog.CatalogService;
import com.openbravo.pos.ticket.ProductInfoExt;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.BorderLayout;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Headless unit tests for {@link AuxiliarFilter}, {@link BundleFilter}, and {@link PaymentsEditor}.
 */
class PanelsFilterAndPaymentsTest {

    @Test
    @DisplayName("Should initialize AuxiliarFilter layout, URNs, and lookup product by reference")
    void shouldVerifyAuxiliarFilter() throws BasicException {
        AppView appView = mock(AppView.class);
        CatalogService catalogService = mock(CatalogService.class);
        when(appView.getBean(CatalogService.class)).thenReturn(catalogService);

        ProductInfoExt prod = new ProductInfoExt();
        prod.setID("p-1");
        prod.setReference("REF-1");
        prod.setCode("123456");
        prod.setName("Aux Product");
        when(catalogService.getProductInfoByReference("REF-1")).thenReturn(prod);

        AuxiliarFilter filter = new AuxiliarFilter();
        filter.init(appView);

        assertSame(filter, filter.getComponent());
        assertEquals("kriolos:panels:auxiliar-filter", filter.getName());
        assertEquals("kriolos:panels:auxiliar-reference", filter.getReferenceField().getName());
        assertEquals("kriolos:panels:auxiliar-reference-button", filter.getReferenceButton().getName());
        assertEquals("kriolos:panels:auxiliar-barcode", filter.getBarcodeField().getName());
        assertEquals("kriolos:panels:auxiliar-barcode-button", filter.getBarcodeButton().getName());
        assertEquals("kriolos:panels:auxiliar-search-field", filter.getSearchField().getName());
        assertEquals("kriolos:panels:auxiliar-search-button", filter.getSearchButton().getName());

        AtomicBoolean fired = new AtomicBoolean(false);
        filter.addActionListener(e -> fired.set(true));

        filter.activate();
        assertNull(filter.createValue());

        filter.getReferenceField().setText("REF-1");
        filter.getReferenceButton().doClick();

        assertTrue(fired.get());
        assertEquals("p-1", filter.createValue());
        assertEquals("REF-1 - Aux Product", filter.getSearchField().getText());
    }

    @Test
    @DisplayName("Should initialize BundleFilter layout, URNs, and lookup product by barcode")
    void shouldVerifyBundleFilter() throws BasicException {
        AppView appView = mock(AppView.class);
        CatalogService catalogService = mock(CatalogService.class);
        when(appView.getBean(CatalogService.class)).thenReturn(catalogService);

        ProductInfoExt prod = new ProductInfoExt();
        prod.setID("b-1");
        prod.setReference("BND-1");
        prod.setCode("999000");
        prod.setName("Bundle Item");
        when(catalogService.getProductInfoByCode("999000")).thenReturn(prod);

        BundleFilter filter = new BundleFilter();
        filter.init(appView);

        assertSame(filter, filter.getComponent());
        assertEquals("kriolos:panels:bundle-filter", filter.getName());
        assertEquals("kriolos:panels:bundle-reference", filter.getReferenceField().getName());
        assertEquals("kriolos:panels:bundle-reference-button", filter.getReferenceButton().getName());
        assertEquals("kriolos:panels:bundle-barcode", filter.getBarcodeField().getName());
        assertEquals("kriolos:panels:bundle-barcode-button", filter.getBarcodeButton().getName());
        assertEquals("kriolos:panels:bundle-search-field", filter.getSearchField().getName());
        assertEquals("kriolos:panels:bundle-search-button", filter.getSearchButton().getName());

        filter.activate();
        filter.getBarcodeField().setText("999000");
        filter.getBarcodeButton().doClick();

        assertEquals("b-1", filter.createValue());
        assertEquals("BND-1 - Bundle Item", filter.getSearchField().getText());
    }

    @Test
    @DisplayName("Should initialize PaymentsEditor layout, URNs, and validate total")
    void shouldVerifyPaymentsEditor() {
        DirtyManager dirty = new DirtyManager();
        PaymentsEditor editor = new PaymentsEditor(dirty);

        assertSame(editor, editor.getComponent());
        assertInstanceOf(BorderLayout.class, editor.getLayout());
        assertEquals("kriolos:panels:payments-editor", editor.getName());
        assertEquals("kriolos:panels:payments-reason", editor.getReasonComboBox().getName());
        assertEquals("kriolos:panels:payments-total", editor.getTotalEditor().getName());
        assertEquals("kriolos:panels:payments-notes", editor.getNotesEditor().getName());
        assertEquals("kriolos:panels:payments-keys", editor.getEditorKeys().getName());

        editor.writeValueInsert();
        assertFalse(editor.isDataValid());

        editor.getTotalEditor().setDoubleValue(15.0);
        assertTrue(editor.isDataValid());
    }
}
