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
package com.openbravo.beans;

import java.awt.Component;
import java.awt.Container;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Headless EDT tests for {@link JPasswordPanel} / {@link JEditorTextPanel}
 * keyboard shortcuts ({@code Enter} -> OK, {@code Escape} -> Cancel).
 */
class JPasswordPanelTest {

    @Test
    void physicalKeyboardEnterInKeypadTriggersOkAndPreservesPassword() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JPasswordPanel panel = new JPasswordPanel();
            JTextField hiddenKeysField = findFirst(panel, JTextField.class);
            assertNotNull(hiddenKeysField, "JEditorKeys hidden text field must exist");

            for (char ch : "1234".toCharArray()) {
                KeyEvent keyTyped = new KeyEvent(
                        hiddenKeysField, KeyEvent.KEY_TYPED, System.currentTimeMillis(),
                        0, KeyEvent.VK_UNDEFINED, ch);
                for (var listener : hiddenKeysField.getKeyListeners()) {
                    listener.keyTyped(keyTyped);
                }
            }
            assertFalse(panel.isAccepted(), "Panel should not be accepted before Enter");

            KeyEvent enterTyped = new KeyEvent(
                    hiddenKeysField, KeyEvent.KEY_TYPED, System.currentTimeMillis(),
                    0, KeyEvent.VK_UNDEFINED, '\n');
            for (var listener : hiddenKeysField.getKeyListeners()) {
                listener.keyTyped(enterTyped);
            }

            assertTrue(panel.isAccepted(), "Pressing Enter must trigger jcmdOK and accept the dialog");
            assertEquals("1234", panel.getValue(), "Entered password value must be preserved");
        });
    }

    @Test
    void enterKeyBindingTriggersOk() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JPasswordPanel panel = new JPasswordPanel();
            Object actionKey = panel.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                    .get(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0));
            assertNotNull(actionKey, "VK_ENTER must be bound on WHEN_ANCESTOR_OF_FOCUSED_COMPONENT");

            var action = panel.getActionMap().get(actionKey);
            assertNotNull(action, "Accept action must be registered in ActionMap");

            action.actionPerformed(new ActionEvent(panel, ActionEvent.ACTION_PERFORMED, "enter"));
            assertTrue(panel.isAccepted(), "VK_ENTER action must trigger jcmdOK");
        });
    }

    @Test
    void escapeKeyBindingTriggersCancel() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JPasswordPanel panel = new JPasswordPanel();
            JButton okBtn = findButtonByName(panel, "kriolos:editor:btn-ok");
            assertNotNull(okBtn, "jcmdOK must have URN kriolos:editor:btn-ok");
            okBtn.doClick();
            assertTrue(panel.isAccepted(), "Precondition: panel accepted via OK");

            Object actionKey = panel.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                    .get(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0));
            assertNotNull(actionKey, "VK_ESCAPE must be bound on WHEN_ANCESTOR_OF_FOCUSED_COMPONENT");

            var action = panel.getActionMap().get(actionKey);
            assertNotNull(action, "Cancel action must be registered in ActionMap");

            action.actionPerformed(new ActionEvent(panel, ActionEvent.ACTION_PERFORMED, "escape"));
            assertFalse(panel.isAccepted(), "VK_ESCAPE action must trigger jcmdCancel");
        });
    }

    private static <T extends Component> T findFirst(Container root, Class<T> type) {
        for (Component child : root.getComponents()) {
            if (type.isInstance(child)) {
                return type.cast(child);
            }
            if (child instanceof Container container) {
                T found = findFirst(container, type);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static JButton findButtonByName(Container root, String name) {
        for (Component child : root.getComponents()) {
            if (child instanceof JButton btn && name.equals(btn.getName())) {
                return btn;
            }
            if (child instanceof Container container) {
                JButton found = findButtonByName(container, name);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
