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

package com.openbravo.pos.payment;

import com.openbravo.pos.config.AppConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.BorderLayout;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Headless unit tests for {@link PaymentPanelKeyboard}, {@link PaymentPanelMagCard},
 * {@link ConfigPaymentPanelEmpty}, and {@link ConfigPaymentPanelGeneric}.
 */
class PaymentSubPanelsAndConfigTest {

    @Test
    @DisplayName("Should initialize ConfigPaymentPanelEmpty layout and URN")
    void shouldVerifyConfigPaymentPanelEmpty() {
        ConfigPaymentPanelEmpty panel = new ConfigPaymentPanelEmpty();
        assertSame(panel, panel.getComponent());
        assertEquals("kriolos:payment:config-empty-panel", panel.getName());
    }

    @Test
    @DisplayName("Should initialize ConfigPaymentPanelGeneric layout, URNs, and round-trip properties")
    void shouldVerifyConfigPaymentPanelGeneric() {
        ConfigPaymentPanelGeneric panel = new ConfigPaymentPanelGeneric();
        assertSame(panel, panel.getComponent());
        assertEquals("kriolos:payment:config-generic-panel", panel.getName());
        assertEquals("kriolos:payment:config-generic-commerce-id", panel.getCommerceIdField().getName());
        assertEquals("kriolos:payment:config-generic-commerce-password", panel.getCommercePasswordField().getName());

        AppConfig config = mock(AppConfig.class);
        panel.getCommerceIdField().setText("MERCHANT-1");
        panel.getCommercePasswordField().setText("secret-pass");
        panel.saveProperties(config);

        verify(config).setProperty("payment.commerceid", "MERCHANT-1");
        verify(config).setProperty(eq("payment.commercepassword"), argThat(val -> val != null && val.startsWith("crypt:")));
    }

    @Test
    @DisplayName("Should initialize PaymentPanelKeyboard layout, URNs, and magcard info")
    void shouldVerifyPaymentPanelKeyboard() {
        JPaymentNotifier notifier = mock(JPaymentNotifier.class);
        PaymentPanelKeyboard panel = new PaymentPanelKeyboard(notifier);

        assertSame(panel, panel.getComponent());
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals("kriolos:payment:panel-keyboard", panel.getName());
        assertEquals("kriolos:payment:panel-keyboard-keys", panel.getEditorKeys().getName());
        assertEquals("kriolos:payment:panel-keyboard-holder", panel.getHolderNameEditor().getName());
        assertEquals("kriolos:payment:panel-keyboard-card-number", panel.getCardNumberEditor().getName());
        assertEquals("kriolos:payment:panel-keyboard-expiration-date", panel.getExpirationDateEditor().getName());

        panel.activate("tx-kb-1", 60.0);
        verify(notifier).setStatus(false, false);

        PaymentInfoMagcard info = panel.getPaymentInfoMagcard();
        assertNotNull(info);
        assertEquals(60.0, info.getTotal(), 0.0001);
        assertEquals("tx-kb-1", info.getTransactionID());
    }

    @Test
    @DisplayName("Should initialize PaymentPanelMagCard layout, URNs, and reset state")
    void shouldVerifyPaymentPanelMagCard() {
        JPaymentNotifier notifier = mock(JPaymentNotifier.class);
        MagCardReader reader = mock(MagCardReader.class);
        PaymentPanelMagCard panel = new PaymentPanelMagCard(reader, notifier);

        assertSame(panel, panel.getComponent());
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals("kriolos:payment:panel-magcard", panel.getName());
        assertEquals("kriolos:payment:panel-magcard-key-factory", panel.getKeyFactoryArea().getName());
        assertEquals("kriolos:payment:panel-magcard-holder", panel.getHolderNameLabel().getName());
        assertEquals("kriolos:payment:panel-magcard-card-number", panel.getCardNumberLabel().getName());
        assertEquals("kriolos:payment:panel-magcard-expiration-date", panel.getExpirationDateLabel().getName());
        assertEquals("kriolos:payment:panel-magcard-reset", panel.getResetButton().getName());
        assertTrue(panel.getResetButton().isEnabled());

        panel.activate("tx-msr-1", 90.0);
        verify(notifier).setStatus(false, false);
        verify(reader).reset();

        PaymentInfoMagcard info = panel.getPaymentInfoMagcard();
        assertNotNull(info);
        assertEquals(90.0, info.getTotal(), 0.0001);
    }
}
