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

import com.openbravo.pos.customers.CustomerInfoExt;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.BorderLayout;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Headless unit tests for {@link JPaymentBank}, {@link JPaymentSlip}, and {@link JPaymentDebt}.
 */
class PaymentBankSlipDebtTest {

    @Test
    @DisplayName("Should initialize JPaymentBank layout, URNs, and execute bank payment")
    void shouldVerifyJPaymentBank() {
        JPaymentNotifier notifier = mock(JPaymentNotifier.class);
        JPaymentBank panel = new JPaymentBank(notifier);

        assertSame(panel, panel.getComponent());
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals("kriolos:payment:bank-panel", panel.getName());
        assertEquals("kriolos:payment:bank-amount", panel.getAmountLabel().getName());
        assertEquals("kriolos:payment:bank-keys", panel.getEditorKeys().getName());
        assertEquals("kriolos:payment:bank-tendered-input", panel.getTenderedEditor().getName());

        panel.activate(null, 75.0, "tx-bank-1");
        verify(notifier).setStatus(true, true);

        PaymentInfo info = panel.executePayment();
        assertInstanceOf(PaymentInfoTicket.class, info);
        assertEquals(75.0, info.getTotal(), 0.0001);
        assertEquals("bank", info.getName());
    }

    @Test
    @DisplayName("Should initialize JPaymentSlip layout, URNs, and execute slip payment")
    void shouldVerifyJPaymentSlip() {
        JPaymentNotifier notifier = mock(JPaymentNotifier.class);
        JPaymentSlip panel = new JPaymentSlip(notifier);

        assertSame(panel, panel.getComponent());
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals("kriolos:payment:slip-panel", panel.getName());
        assertEquals("kriolos:payment:slip-amount", panel.getAmountLabel().getName());
        assertEquals("kriolos:payment:slip-keys", panel.getEditorKeys().getName());
        assertEquals("kriolos:payment:slip-tendered-input", panel.getTenderedEditor().getName());

        panel.activate(null, 42.5, "tx-slip-1");
        verify(notifier).setStatus(true, true);

        PaymentInfo info = panel.executePayment();
        assertInstanceOf(PaymentInfoTicket.class, info);
        assertEquals(42.5, info.getTotal(), 0.0001);
        assertEquals("slip", info.getName());
    }

    @Test
    @DisplayName("Should initialize JPaymentDebt layout, URNs, and validate customer debt limits")
    void shouldVerifyJPaymentDebt() {
        JPaymentNotifier notifier = mock(JPaymentNotifier.class);
        JPaymentDebt panel = new JPaymentDebt(notifier);

        assertSame(panel, panel.getComponent());
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals("kriolos:payment:debt-panel", panel.getName());
        assertEquals("kriolos:payment:debt-amount", panel.getAmountLabel().getName());
        assertEquals("kriolos:payment:debt-customer-name", panel.getCustomerNameField().getName());
        assertEquals("kriolos:payment:debt-max-debt", panel.getMaxDebtField().getName());
        assertEquals("kriolos:payment:debt-current-debt", panel.getCurrentDebtField().getName());
        assertEquals("kriolos:payment:debt-message", panel.getMessageArea().getName());
        assertEquals("kriolos:payment:debt-keys", panel.getEditorKeys().getName());
        assertEquals("kriolos:payment:debt-tendered-input", panel.getTenderedEditor().getName());

        panel.activate(null, 30.0, "tx-debt-1");
        verify(notifier).setStatus(false, false);
        assertFalse(panel.getEditorKeys().isEnabled());

        CustomerInfoExt customer = new CustomerInfoExt("cust-1");
        customer.setName("Bob");
        customer.setMaxdebt(200.0);
        customer.setAccdebt(50.0);

        panel.activate(customer, 30.0, "tx-debt-2");
        verify(notifier).setStatus(true, true);
        assertEquals("Bob", panel.getCustomerNameField().getText());
        assertTrue(panel.getEditorKeys().isEnabled());

        PaymentInfo info = panel.executePayment();
        assertInstanceOf(PaymentInfoTicket.class, info);
        assertEquals(30.0, info.getTotal(), 0.0001);
        assertEquals("debt", info.getName());
    }
}
