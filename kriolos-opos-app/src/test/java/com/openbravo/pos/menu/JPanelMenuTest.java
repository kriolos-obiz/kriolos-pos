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

package com.openbravo.pos.menu;

import com.openbravo.basic.BasicException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JLabel;
import java.awt.BorderLayout;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Headless unit tests for {@link JPanelMenu}.
 */
class JPanelMenuTest {

    private MenuDefinition menuDefinition;
    private JPanelMenu panel;

    @BeforeEach
    void setUp() {
        menuDefinition = mock(MenuDefinition.class);
        when(menuDefinition.getTitle()).thenReturn("Main Menu");
        panel = new JPanelMenu(menuDefinition);
    }

    @Test
    @DisplayName("Should initialize programmatic layout and anchor canonical Rule 7.2 URN identifiers")
    void shouldInitializeLayoutAndUrns() {
        assertSame(panel, panel.getComponent());
        assertEquals("Main Menu", panel.getTitle());
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals("kriolos:menu:panel-menu", panel.getName());

        assertNotNull(panel.getMenuContainer());
        assertEquals("kriolos:menu:container", panel.getMenuContainer().getName());
    }

    @Test
    @DisplayName("Should add title and entry components to menu container")
    void shouldAddTitleAndEntries() {
        panel.addTitle(new JLabel("Section"));
        panel.addEntry(new JButton("Item 1"));
        panel.addEntry(new JButton("Item 2"));

        assertEquals(2, panel.getMenuContainer().getComponentCount());
    }

    @Test
    @DisplayName("Should populate menu elements once on activate and deactivate cleanly")
    void shouldActivateOnceAndDeactivate() throws BasicException {
        MenuElement elem = mock(MenuElement.class);
        when(menuDefinition.countMenuElements()).thenReturn(1);
        when(menuDefinition.getMenuElement(0)).thenReturn(elem);

        panel.activate();
        panel.activate();

        verify(elem, times(1)).addComponent(panel);
        assertTrue(panel.deactivate());
    }
}
