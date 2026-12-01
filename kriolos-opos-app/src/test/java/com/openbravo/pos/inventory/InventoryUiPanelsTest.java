package com.openbravo.pos.inventory;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Headless Swing unit tests for modernized {@code inventory/} UI components.
 */
class InventoryUiPanelsTest {

    @Test
    void inventoryUiPanelsAnchorRule72UrnsAndContracts() throws Exception {
        assertTrue(JPanel.class.isAssignableFrom(AttributesEditor.class));
        assertTrue(JPanel.class.isAssignableFrom(AttributeSetsEditor.class));
        assertTrue(JPanel.class.isAssignableFrom(AttributeUseEditor.class));
        assertTrue(JPanel.class.isAssignableFrom(AttributeValuesEditor.class));
        assertTrue(JPanel.class.isAssignableFrom(AuxiliarEditor.class));
        assertTrue(JPanel.class.isAssignableFrom(BundleEditor.class));
        assertTrue(JPanel.class.isAssignableFrom(CategoriesEditor.class));
        assertTrue(JPanel.class.isAssignableFrom(LocationsView.class));
        assertTrue(JPanel.class.isAssignableFrom(MaterialFilter.class));
        assertTrue(JPanel.class.isAssignableFrom(ProductsEditor.class));
        assertTrue(JPanel.class.isAssignableFrom(ProductsWarehouseEditor.class));
        assertTrue(JPanel.class.isAssignableFrom(StockDiaryEditor.class));
        assertTrue(JPanel.class.isAssignableFrom(TaxCategoriesEditor.class));
        assertTrue(JPanel.class.isAssignableFrom(TaxCustCategoriesEditor.class));
        assertTrue(JPanel.class.isAssignableFrom(TaxEditor.class));
        assertTrue(JPanel.class.isAssignableFrom(UomEditor.class));

        SwingUtilities.invokeAndWait(() -> {
            assertEquals("kriolos:inventory:attribute-filter", new AttributeFilter().getName());
            assertEquals("kriolos:inventory:attribute-set-filter", new AttributeSetFilter().getName());
            assertEquals("kriolos:inventory:inventory-lines", new JInventoryLines().getName());
        });
    }
}
