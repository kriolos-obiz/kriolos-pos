package com.openbravo.pos.payment;

import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Headless Swing unit tests for {@link PaymentPanelEMV}.
 */
class PaymentPanelEMVTest {

    @Test
    void paymentPanelEmvAnchorsRule72Urns() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            PaymentPanelEMV panel = new PaymentPanelEMV((isPositive, isComplete) -> {});
            assertEquals("kriolos:payment:panel-emv", panel.getName());
            assertNotNull(panel.getStatusLabel());
            assertEquals("kriolos:payment:panel-emv:status-label", panel.getStatusLabel().getName());
            panel.activate("TX-1", 10.0);
        });
    }
}
