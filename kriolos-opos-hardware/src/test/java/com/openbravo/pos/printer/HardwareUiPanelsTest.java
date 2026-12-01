package com.openbravo.pos.printer;

import com.openbravo.pos.printer.javapos.DeviceFiscalPrinterJavaPOS;
import com.openbravo.pos.printer.screen.DeviceDisplayPanel;
import com.openbravo.pos.printer.screen.DeviceDisplayWindow;
import java.awt.GraphicsEnvironment;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Headless Swing unit tests for {@code kriolos-opos-hardware} UI panels.
 */
class HardwareUiPanelsTest {

    @Test
    void deviceDisplayPanelAnchorsRule72UrnsAndWindowContract() throws Exception {
        assertTrue(JFrame.class.isAssignableFrom(DeviceDisplayWindow.class));
        assertTrue(JPanel.class.isAssignableFrom(DeviceFiscalPrinterJavaPOS.class));

        SwingUtilities.invokeAndWait(() -> {
            DeviceDisplayPanel panel = new DeviceDisplayPanel();
            assertEquals("kriolos:hardware:device-display-panel", panel.getName());
            panel.writeVisor(0, "Line 1", "Line 2");

            if (!GraphicsEnvironment.isHeadless()) {
                DeviceDisplayWindow window = new DeviceDisplayWindow();
                assertEquals("kriolos:hardware:device-display-window", window.getName());
                window.dispose();
            }
        });
    }
}
