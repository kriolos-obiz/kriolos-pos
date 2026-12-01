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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.BorderLayout;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Headless unit tests for {@link JPaymentFree}, {@link JPaymentRefund}, and {@link PaymentPanelBasic}.
 */
class PaymentSimplePanelsTest {

    @Test
    @DisplayName("Should initialize JPaymentFree layout, URNs, and execute free payment")
    void shouldVerifyJPaymentFree() {
        JPaymentNotifier notifier = mock(JPaymentNotifier.class);
        JPaymentFree panel = new JPaymentFree(notifier);

        assertSame(panel, panel.getComponent());
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals("kriolos:payment:free-panel", panel.getName());
        assertEquals("kriolos:payment:free-message", panel.getMessageLabel().getName());

        panel.activate(null, 0.0, "tx-free-1");
        verify(notifier, times(1)).setStatus(true, true);

        PaymentInfo info = panel.executePayment();
        assertInstanceOf(PaymentInfoFree.class, info);
        assertEquals(0.0, info.getTotal(), 0.0001);
    }

    @Test
    @DisplayName("Should initialize JPaymentRefund layout, URNs, and execute refund payment")
    void shouldVerifyJPaymentRefund() {
        JPaymentNotifier notifier = mock(JPaymentNotifier.class);
        JPaymentRefund panel = new JPaymentRefund(notifier, "cashrefund");

        assertSame(panel, panel.getComponent());
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals("kriolos:payment:refund-panel", panel.getName());
        assertEquals("kriolos:payment:refund-message", panel.getMessageLabel().getName());

        panel.activate(null, -25.5, "tx-ref-1");
        verify(notifier, times(1)).setStatus(true, true);

        PaymentInfo info = panel.executePayment();
        assertInstanceOf(PaymentInfoTicket.class, info);
        assertEquals(-25.5, info.getTotal(), 0.0001);
    }

    @Test
    @DisplayName("Should initialize PaymentPanelBasic layout, URNs, and return magcard or refund info")
    void shouldVerifyPaymentPanelBasic() {
        JPaymentNotifier notifier = mock(JPaymentNotifier.class);
        PaymentPanelBasic panel = new PaymentPanelBasic(notifier);

        assertSame(panel, panel.getComponent());
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals("kriolos:payment:basic-panel", panel.getName());
        assertEquals("kriolos:payment:basic-message", panel.getMessageLabel().getName());

        panel.activate("tx-card-1", 40.0);
        verify(notifier, times(1)).setStatus(true, true);
        PaymentInfoMagcard saleInfo = panel.getPaymentInfoMagcard();
        assertNotNull(saleInfo);
        assertFalse(saleInfo instanceof PaymentInfoMagcardRefund);
        assertEquals(40.0, saleInfo.getTotal(), 0.0001);

        panel.activate("tx-card-2", -15.0);
        PaymentInfoMagcard refundInfo = panel.getPaymentInfoMagcard();
        assertInstanceOf(PaymentInfoMagcardRefund.class, refundInfo);
        assertEquals(-15.0, refundInfo.getTotal(), 0.0001);
    }
}
