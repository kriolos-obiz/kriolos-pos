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

package com.openbravo.pos.suppliers;

import com.openbravo.pos.sales.SharedTicketService;
import com.openbravo.pos.sales.TicketsEditor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.event.ActionListener;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

/**
 * Headless unit tests for {@link OrderSupplierList}.
 */
class OrderSupplierListTest {

    private OrderSupplierList panel;

    @BeforeEach
    void setUp() {
        SupplierService supplierService = mock(SupplierService.class);
        TicketsEditor ticketsEditor = mock(TicketsEditor.class);
        SharedTicketService sharedTicketService = mock(SharedTicketService.class);
        panel = new OrderSupplierList(supplierService, null, ticketsEditor, sharedTicketService);
    }

    @Test
    @DisplayName("Should initialize programmatic layout and anchor canonical Rule 7.2 URN identifiers")
    void shouldInitializeLayoutAndUrns() {
        assertSame(panel, panel.getComponent());
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals(new Dimension(256, 560), panel.getPreferredSize());
        assertEquals("kriolos:suppliers:order-list-panel", panel.getName());

        assertNotNull(panel.getSuppliersPanel());
        assertInstanceOf(CardLayout.class, panel.getSuppliersPanel().getLayout());
        assertEquals("kriolos:suppliers:order-list-container", panel.getSuppliersPanel().getName());
    }

    @Test
    @DisplayName("Should propagate component enablement to container and panel")
    void shouldPropagateComponentEnablement() {
        panel.setComponentEnabled(false);
        assertFalse(panel.isEnabled());
        assertFalse(panel.getSuppliersPanel().isEnabled());

        panel.setComponentEnabled(true);
        assertTrue(panel.isEnabled());
        assertTrue(panel.getSuppliersPanel().isEnabled());
    }

    @Test
    @DisplayName("Should register and remove ActionListeners and guard loadPartners")
    void shouldManageActionListenersAndGuardLoadPartners() {
        ActionListener listener = mock(ActionListener.class);
        panel.addActionListener(listener);
        assertEquals(1, panel.listeners.getListenerCount(ActionListener.class));

        panel.removeActionListener(listener);
        assertEquals(0, panel.listeners.getListenerCount(ActionListener.class));

        assertThrows(UnsupportedOperationException.class, () -> panel.loadPartners());
    }
}
