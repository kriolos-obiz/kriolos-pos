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

package com.openbravo.pos.panels;

import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.ListCellRendererBasic;
import com.openbravo.data.user.EditorRecord;
import com.openbravo.data.user.ListProvider;
import com.openbravo.data.user.SaveProvider;
import com.openbravo.pos.admin.PeopleView;
import com.openbravo.pos.admin.RolesView;
import com.openbravo.pos.customers.CustomersView;
import com.openbravo.pos.inventory.CategoriesEditor;
import com.openbravo.pos.inventory.ProductsEditor;
import com.openbravo.pos.suppliers.SuppliersView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.ListCellRenderer;
import javax.swing.SwingUtilities;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Headless unit tests for {@link JPanelTable}.
 */
class JPanelTableTest {

    private JPanelTable panel;

    @BeforeEach
    void setUp() {
        panel = new JPanelTable() {
            @Override
            protected void init() {
            }

            @Override
            public EditorRecord<?> getEditor() {
                return null;
            }

            @Override
            public ListProvider<?> getListProvider() {
                return null;
            }

            @Override
            public SaveProvider<?> getSaveProvider() {
                return null;
            }

            @Override
            public String getTitle() {
                return "Test Table";
            }
        };
    }

    @Test
    @DisplayName("Should initialize programmatic layout and anchor canonical Rule 7.2 URN identifiers")
    void shouldInitializeLayoutAndUrns() {
        assertSame(panel, panel.getBean());
        assertSame(panel, panel.getComponent());
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals("kriolos:panels:table-panel", panel.getName());

        assertNotNull(panel.getContainer());
        assertInstanceOf(BorderLayout.class, panel.getContainer().getLayout());
        assertEquals("kriolos:panels:table-container", panel.getContainer().getName());

        assertNotNull(panel.getToolbar());
        assertInstanceOf(FlowLayout.class, panel.getToolbar().getLayout());
        assertEquals("kriolos:panels:table-toolbar", panel.getToolbar().getName());
    }

    @Test
    @DisplayName("Should deactivate cleanly when BrowsableEditableData is not initialized")
    void shouldDeactivateCleanly() {
        assertTrue(panel.deactivate());
    }

    @Test
    @DisplayName("Should lay out editor on activation and avoid duplicating navigation chrome on re-activation (KP-240)")
    void shouldDisplayEditorOnNavigationAndAvoidDuplicateChromeOnReactivation() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JPanel editorPanel = new JPanel(new BorderLayout());
            JLabel valueLabel = new JLabel();
            editorPanel.add(valueLabel, BorderLayout.CENTER);

            EditorRecord<String> editor = new EditorRecord<>() {
                @Override
                public void writeValueEOF() {
                    valueLabel.setText("");
                }

                @Override
                public void writeValueInsert() {
                    valueLabel.setText("NEW");
                }

                @Override
                public void writeValueEdit(String value) {
                    valueLabel.setText(value);
                }

                @Override
                public void writeValueDelete(String value) {
                    valueLabel.setText(value);
                }

                @Override
                public String createValue() {
                    return valueLabel.getText();
                }

                @Override
                public Component getComponent() {
                    return editorPanel;
                }

                @Override
                public void refresh() {
                }
            };

            ListProvider<String> listProvider = new ListProvider<>() {
                @Override
                public List<String> loadData() {
                    return List.of("Alpha", "Beta");
                }

                @Override
                public List<String> refreshData() {
                    return loadData();
                }
            };

            JPanelTable tablePanel = new JPanelTable() {
                @Override
                protected void init() {
                }

                @Override
                public EditorRecord<?> getEditor() {
                    return editor;
                }

                @Override
                public ListProvider<?> getListProvider() {
                    return listProvider;
                }

                @Override
                public SaveProvider<?> getSaveProvider() {
                    return null;
                }

                @Override
                public ListCellRenderer<?> getListCellRenderer() {
                    return new ListCellRendererBasic(v -> v != null ? v.toString() : "");
                }

                @Override
                public String getTitle() {
                    return "Navigation Test";
                }
            };

            try {
                tablePanel.init(null);
                tablePanel.setSize(800, 600);
                tablePanel.activate();
                tablePanel.doLayout();
                tablePanel.getContainer().doLayout();
                editorPanel.doLayout();

                assertEquals("Alpha", valueLabel.getText(), "First record must populate editor on activation");
                assertFalse(editorPanel.isValid(), "Unattached JPanel must preserve AWT Component.isValid() contract");
                assertTrue(editorPanel.getWidth() > 0 && editorPanel.getHeight() > 0,
                        "Editor component must receive non-zero bounds in container layout");

                int containerCount = tablePanel.getContainer().getComponentCount();
                int toolbarCount = tablePanel.getToolbar().getComponentCount();

                tablePanel.bd.moveNext();
                assertEquals("Beta", valueLabel.getText(), "Navigating to next row must update editor immediately");

                // Re-activating cached panel must not duplicate navigator/toolbar widgets
                tablePanel.activate();
                assertEquals(containerCount, tablePanel.getContainer().getComponentCount(),
                        "Re-activation must not duplicate container children");
                assertEquals(toolbarCount, tablePanel.getToolbar().getComponentCount(),
                        "Re-activation must not duplicate toolbar controls");
            } catch (BasicException e) {
                fail("Unexpected BasicException during JPanelTable activation/navigation", e);
            }
        });
    }

    @ParameterizedTest
    @ValueSource(classes = {
        CustomersView.class,
        SuppliersView.class,
        CategoriesEditor.class,
        ProductsEditor.class,
        PeopleView.class,
        RolesView.class
    })
    @DisplayName("Editor JPanel classes must never override java.awt.Component.isValid() (KP-240)")
    void editorPanelsMustNotOverrideComponentIsValid(Class<?> editorClass) throws NoSuchMethodException {
        assertEquals(Component.class, editorClass.getMethod("isValid").getDeclaringClass(),
                editorClass.getSimpleName() + " must not override java.awt.Component.isValid(); use isFormValid() instead");
    }
}
