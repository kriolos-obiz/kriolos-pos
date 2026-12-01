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

package com.openbravo.pos.imports;

import com.openbravo.pos.catalog.CatalogService;
import com.openbravo.pos.config.AppConfig;
import com.openbravo.pos.customers.CustomerService;
import com.openbravo.pos.inventory.DataLogicInventory;
import com.openbravo.pos.panels.AppView;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Headless unit tests for {@link JPanelCSV}, {@link CustomerCSVImport},
 * {@link JPanelCSVImport}, and {@link StockQtyImport}.
 */
class ImportsViewsTest {

    private AppView mockAppView() {
        AppView appView = mock(AppView.class);
        AppConfig props = mock(AppConfig.class);
        when(props.getHost()).thenReturn("localhost");
        when(appView.getProperties()).thenReturn(props);
        when(appView.getBean(CatalogService.class)).thenReturn(mock(CatalogService.class));
        when(appView.getBean(CustomerService.class)).thenReturn(mock(CustomerService.class));
        when(appView.getBean(DataLogicInventory.class)).thenReturn(mock(DataLogicInventory.class));
        return appView;
    }

    @Test
    @DisplayName("Should initialize JPanelCSV layout and URN")
    void shouldVerifyJPanelCSV() {
        JPanelCSV panel = new JPanelCSV();
        assertEquals("kriolos:imports:csv-panel", panel.getName());
    }

    @Test
    @DisplayName("Should initialize CustomerCSVImport URNs and controls")
    void shouldVerifyCustomerCSVImport() {
        CustomerCSVImport panel = new CustomerCSVImport(mockAppView());
        assertSame(panel, panel.getComponent());
        assertEquals("kriolos:imports:customer-csv-import", panel.getName());
        assertEquals("kriolos:imports:customer-file-name", panel.getFileNameField().getName());
        assertEquals("kriolos:imports:customer-read-button", panel.getReadButton().getName());
        assertEquals("kriolos:imports:customer-import-button", panel.getImportButton().getName());
        assertEquals("kriolos:imports:customer-reset-button", panel.getResetButton().getName());
        assertEquals("kriolos:imports:customer-progress", panel.getProgressBar().getName());
    }

    @Test
    @DisplayName("Should initialize JPanelCSVImport URNs and controls")
    void shouldVerifyJPanelCSVImport() {
        JPanelCSVImport panel = new JPanelCSVImport(mockAppView());
        assertSame(panel, panel.getComponent());
        assertEquals("kriolos:imports:product-csv-import", panel.getName());
        assertEquals("kriolos:imports:product-file-name", panel.getFileNameField().getName());
        assertEquals("kriolos:imports:product-read-button", panel.getReadButton().getName());
        assertEquals("kriolos:imports:product-import-button", panel.getImportButton().getName());
        assertEquals("kriolos:imports:product-reset-button", panel.getResetButton().getName());
        assertEquals("kriolos:imports:product-progress", panel.getProgressBar().getName());
    }

    @Test
    @DisplayName("Should initialize StockQtyImport URNs and controls")
    void shouldVerifyStockQtyImport() {
        StockQtyImport panel = new StockQtyImport(mockAppView());
        assertSame(panel, panel.getComponent());
        assertEquals("kriolos:imports:stock-qty-import", panel.getName());
        assertEquals("kriolos:imports:stock-file-name", panel.getFileNameField().getName());
        assertEquals("kriolos:imports:stock-read-button", panel.getReadButton().getName());
        assertEquals("kriolos:imports:stock-import-button", panel.getImportButton().getName());
        assertEquals("kriolos:imports:stock-reset-button", panel.getResetButton().getName());
        assertEquals("kriolos:imports:stock-progress", panel.getProgressBar().getName());
    }
}
