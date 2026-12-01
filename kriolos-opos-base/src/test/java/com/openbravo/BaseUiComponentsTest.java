package com.openbravo;

import com.openbravo.beans.JCalendarPanel;
import com.openbravo.beans.JClockPanel;
import com.openbravo.beans.JNumberKeys;
import com.openbravo.beans.JTimePanel;
import com.openbravo.data.gui.JImageEditor;
import com.openbravo.data.gui.JImageViewer;
import com.openbravo.editor.JEditorKeys;
import com.openbravo.editor.JEditorString;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Headless Swing unit tests for {@code kriolos-opos-base} UI components.
 */
class BaseUiComponentsTest {

    @Test
    void baseUiComponentsAnchorRule72Urns() throws Exception {
        assertTrue(JPanel.class.isAssignableFrom(JCalendarPanel.class));
        assertTrue(JPanel.class.isAssignableFrom(JNumberKeys.class));
        assertTrue(JPanel.class.isAssignableFrom(JTimePanel.class));
        assertTrue(JPanel.class.isAssignableFrom(JImageEditor.class));
        assertTrue(JPanel.class.isAssignableFrom(JImageViewer.class));
        assertTrue(JPanel.class.isAssignableFrom(JEditorKeys.class));

        SwingUtilities.invokeAndWait(() -> {
            assertEquals("kriolos:base:clock-panel", new JClockPanel().getName());
            assertEquals("kriolos:base:editor-abstract", new JEditorString().getName());
        });
    }
}
