package com.openbravo.pos.sales;

import com.openbravo.editor.JEditorKeys;
import com.openbravo.pos.sales.restaurant.FloorsEditor;
import com.openbravo.pos.sales.restaurant.JCalendarItemRenderer;
import com.openbravo.pos.sales.restaurant.JTicketsBagRestaurant;
import com.openbravo.pos.sales.restaurant.JTicketsBagRestaurantRes;
import com.openbravo.pos.sales.restaurant.PlacesEditor;
import com.openbravo.pos.sales.shared.JTicketsBagShared;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Headless Swing unit tests for modernized {@code sales/} UI components.
 */
class SalesUiPanelsTest {

    @Test
    @SuppressWarnings("deprecation")
    void salesUiPanelsAnchorRule72UrnsAndContracts() throws Exception {
        assertTrue(JPanel.class.isAssignableFrom(JPanelButtons.class));
        assertTrue(JPanel.class.isAssignableFrom(JRefundLines.class));
        assertTrue(JPanel.class.isAssignableFrom(JTicketCatalogLines.class));
        assertTrue(JPanel.class.isAssignableFrom(JTicketLines.class));
        assertTrue(JPanel.class.isAssignableFrom(SimpleReceipt.class));
        assertTrue(JPanel.class.isAssignableFrom(FloorsEditor.class));
        assertTrue(JPanel.class.isAssignableFrom(PlacesEditor.class));
        assertTrue(JPanel.class.isAssignableFrom(JTicketsBagRestaurant.class));
        assertTrue(JPanel.class.isAssignableFrom(JTicketsBagRestaurantRes.class));
        assertTrue(JPanel.class.isAssignableFrom(JTicketsBagShared.class));

        SwingUtilities.invokeAndWait(() -> {
            JProductAttEditItem attEditItem = new JProductAttEditItem("att-1", "Size", "M", new JEditorKeys());
            assertEquals("kriolos:sales:product-att-edit-item", attEditItem.getName());

            JProductAttListItem attListItem = new JProductAttListItem("att-2", "Color", "Red", List.of("Red", "Blue"));
            assertEquals("kriolos:sales:product-att-list-item", attListItem.getName());

            JTicketsBagTicketBag ticketBag = new JTicketsBagTicketBag(null);
            assertEquals("kriolos:sales:tickets-bag-ticket-bag", ticketBag.getName());

            JCalendarItemRenderer calendarItemRenderer = new JCalendarItemRenderer();
            assertEquals("kriolos:sales:restaurant:calendar-item-renderer", calendarItemRenderer.getName());
        });
    }
}
