package com.openbravo.pos.ticket;

import com.openbravo.editor.JEditorKeys;
import com.openbravo.pos.config.AppConfig;
import com.openbravo.pos.forms.ApplicationShell;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Headless Swing unit tests for the 8 {@code ticket/} filter panels.
 */
class TicketFilterPanelsTest {

    @Test
    void allTicketFilterPanelsAnchorRule72Urns() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ApplicationShell stubShell = new ApplicationShell(AppConfig.getInstance()) {
                @Override
                public <T> T getBean(Class<T> beanClass) {
                    return null;
                }
            };
            JEditorKeys keys = new JEditorKeys();

            CategoryFilter categoryFilter = new CategoryFilter();
            assertEquals("kriolos:ticket:category-filter", categoryFilter.getName());
            assertEquals("kriolos:ticket:category-filter:category", categoryFilter.getCategoryComboBox().getName());

            LocationFilterSales locationFilterSales = new LocationFilterSales(stubShell, keys);
            assertEquals("kriolos:ticket:location-filter-sales", locationFilterSales.getName());
            assertEquals("kriolos:ticket:location-filter-sales:category", locationFilterSales.getCategoryComboBox().getName());
            assertEquals("kriolos:ticket:location-filter-sales:name", locationFilterSales.getNameEditor().getName());

            ProductFilter productFilter = new ProductFilter();
            assertEquals("kriolos:ticket:product-filter", productFilter.getName());
            assertEquals("kriolos:ticket:product-filter:category", productFilter.getCategoryComboBox().getName());
            assertEquals("kriolos:ticket:product-filter:barcode", productFilter.getBarcodeField().getName());
            assertEquals("kriolos:ticket:product-filter:btn-reset", productFilter.getResetButton().getName());

            ProductFilter1 productFilter1 = new ProductFilter1();
            assertEquals("kriolos:ticket:product-filter-1", productFilter1.getName());
            assertEquals("kriolos:ticket:product-filter-1:category", productFilter1.getCategoryComboBox().getName());
            assertEquals("kriolos:ticket:product-filter-1:barcode", productFilter1.getBarcodeField().getName());
            assertEquals("kriolos:ticket:product-filter-1:btn-reset", productFilter1.getResetButton().getName());

            ProductFilter2 productFilter2 = new ProductFilter2();
            assertEquals("kriolos:ticket:product-filter-2", productFilter2.getName());
            assertEquals("kriolos:ticket:product-filter-2:category", productFilter2.getCategoryComboBox().getName());
            assertEquals("kriolos:ticket:product-filter-2:barcode", productFilter2.getBarcodeField().getName());
            assertEquals("kriolos:ticket:product-filter-2:btn-reset", productFilter2.getResetButton().getName());

            ProductFilter3 productFilter3 = new ProductFilter3();
            assertEquals("kriolos:ticket:product-filter-3", productFilter3.getName());
            assertEquals("kriolos:ticket:product-filter-3:category", productFilter3.getCategoryComboBox().getName());
            assertEquals("kriolos:ticket:product-filter-3:barcode", productFilter3.getBarcodeField().getName());
            assertEquals("kriolos:ticket:product-filter-3:btn-reset", productFilter3.getResetButton().getName());

            ProductFilter4 productFilter4 = new ProductFilter4();
            assertEquals("kriolos:ticket:product-filter-4", productFilter4.getName());
            assertEquals("kriolos:ticket:product-filter-4:category", productFilter4.getCategoryComboBox().getName());
            assertEquals("kriolos:ticket:product-filter-4:barcode", productFilter4.getBarcodeField().getName());
            assertEquals("kriolos:ticket:product-filter-4:name", productFilter4.getNameField().getName());
            assertEquals("kriolos:ticket:product-filter-4:btn-reset", productFilter4.getResetButton().getName());

            ProductFilterSales productFilterSales = new ProductFilterSales(stubShell, keys);
            assertEquals("kriolos:ticket:product-filter-sales", productFilterSales.getName());
            assertEquals("kriolos:ticket:product-filter-sales:category", productFilterSales.getCategoryComboBox().getName());
            assertEquals("kriolos:ticket:product-filter-sales:name", productFilterSales.getNameEditor().getName());
            assertEquals("kriolos:ticket:product-filter-sales:btn-reset", productFilterSales.getResetButton().getName());
        });
    }
}
