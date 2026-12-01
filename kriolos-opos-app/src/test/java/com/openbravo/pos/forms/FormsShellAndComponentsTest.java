package com.openbravo.pos.forms;

import com.openbravo.pos.admin.SecurityService;
import com.openbravo.pos.config.AppConfig;
import com.openbravo.pos.forms.components.AuthenticationPanel;
import com.openbravo.pos.forms.components.ErrorPanel;
import java.awt.GraphicsEnvironment;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Headless Swing unit tests for {@link ApplicationShell}, {@link WindowShell},
 * {@link AuthenticationPanel}, and {@link ErrorPanel}.
 */
class FormsShellAndComponentsTest {

    @Test
    void applicationShellAnchorsRule72Urns() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AppConfig config = AppConfig.getInstance();
            ApplicationShell shell = new ApplicationShell(config);

            assertEquals("kriolos:app:shell", shell.getName());
            assertNotNull(shell.getTopPanel());
            assertEquals("kriolos:forms:application-shell:top-panel", shell.getTopPanel().getName());
            assertEquals("kriolos:forms:application-shell:content-container", shell.getContentContainerPanel().getName());
            assertEquals("kriolos:forms:application-shell:status-bar", shell.getStatusBarPanel().getName());
            assertEquals("kriolos:forms:application-shell:info-label", shell.getAppInfoLabel().getName());
            assertEquals("kriolos:forms:application-shell:exit-button", shell.getAppExitButton().getName());
        });
    }

    @Test
    void authenticationPanelAnchorsRule72Urns() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AppConfig config = AppConfig.getInstance();
            ApplicationShell shell = new ApplicationShell(config);
            AuthenticationPanel panel = new AuthenticationPanel(shell, (SecurityService) null, config, user -> {});

            assertEquals("kriolos:auth:panel", panel.getName());
            assertEquals("kriolos:auth:main-panel", panel.getMainPanel().getName());
            assertEquals("kriolos:auth:left-panel", panel.getLeftPanel().getName());
            assertEquals("kriolos:auth:scroll-users", panel.getUsersListScrollPane().getName());
            assertEquals("kriolos:auth:txt-barcode-keys", panel.getKeysField().getName());
            assertEquals("kriolos:auth:lbl-login-header", panel.getHeaderLabel().getName());
            assertEquals("kriolos:auth:lbl-vendor-image", panel.getVendorImageLabel().getName());
        });
    }

    @Test
    void errorPanelAnchorsRule72UrnsAndDisplaysExceptionMessage() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ErrorPanel panel = new ErrorPanel(null, new IllegalStateException("Test shell error"));

            assertEquals("kriolos:error:panel", panel.getName());
            assertEquals("kriolos:error:label", panel.getErrorLabel().getName());
            assertEquals("kriolos:error:scroll", panel.getExceptionScrollPane().getName());
            assertEquals("kriolos:error:txt-exception", panel.getExceptionTextArea().getName());
            assertEquals("Test shell error", panel.getExceptionTextArea().getText());
        });
    }

    @Test
    void windowShellContractAndHeadedInstantiation() throws Exception {
        assertTrue(JFrame.class.isAssignableFrom(WindowShell.class));
        if (!GraphicsEnvironment.isHeadless()) {
            SwingUtilities.invokeAndWait(() -> {
                WindowShell windowShell = new WindowShell(AppConfig.getInstance());
                assertEquals("kriolos:window:shell", windowShell.getName());
                assertNotNull(windowShell.getApplicationShell());
                windowShell.dispose();
            });
        }
    }
}
