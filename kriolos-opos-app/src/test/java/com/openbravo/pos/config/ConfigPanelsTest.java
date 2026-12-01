package com.openbravo.pos.config;

import java.awt.GraphicsEnvironment;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Headless Swing unit tests for the 11 {@code config/} UI classes.
 */
class ConfigPanelsTest {

    @Test
    void allConfigPanelsAnchorRule72Urns() throws Exception {
        assertTrue(JFrame.class.isAssignableFrom(JFrmConfig.class));

        SwingUtilities.invokeAndWait(() -> {
            assertEquals("kriolos:config:company", new JPanelConfigCompany().getName());
            assertEquals("kriolos:config:erp", new JPanelConfigERP().getName());
            assertEquals("kriolos:config:general", new JPanelConfigGeneral().getName());
            assertEquals("kriolos:config:locale", new JPanelConfigLocale().getName());
            assertEquals("kriolos:config:payment", new JPanelConfigPayment().getName());
            assertEquals("kriolos:config:peripheral", new JPanelConfigPeripheral().getName());
            assertEquals("kriolos:config:system", new JPanelConfigSystem().getName());
            assertEquals("kriolos:config:configuration", new JPanelConfiguration(AppConfig.getInstance()).getName());
            assertEquals("kriolos:config:ticket-setup", new JPanelTicketSetup().getName());
            assertEquals("kriolos:config:parameters-printer", new ParametersPrinter(new String[]{"Default"}).getName());

            if (!GraphicsEnvironment.isHeadless()) {
                JFrmConfig frame = new JFrmConfig(AppConfig.getInstance());
                assertEquals("kriolos:config:frame", frame.getName());
                frame.dispose();
            }
        });
    }
}
