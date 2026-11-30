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

import com.openbravo.basic.BasicException;
import com.openbravo.pos.config.AppConfig;
import com.openbravo.pos.panels.AppView;
import com.openbravo.pos.voucher.VoucherInfo;
import com.openbravo.pos.voucher.VoucherService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Headless unit tests for {@link JPaymentVoucher}, {@link JPaymentCard}, and {@link JPaymentMagcard}.
 */
class PaymentVoucherCardMagcardTest {

    @Test
    @DisplayName("Should initialize JPaymentCard layout, URNs, and execute card payment")
    void shouldVerifyJPaymentCard() {
        JPaymentNotifier notifier = mock(JPaymentNotifier.class);
        JPaymentCard panel = new JPaymentCard(notifier);

        assertSame(panel, panel.getComponent());
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals("kriolos:payment:card-panel", panel.getName());
        assertEquals("kriolos:payment:card-amount", panel.getAmountLabel().getName());
        assertEquals("kriolos:payment:card-keys", panel.getEditorKeys().getName());
        assertEquals("kriolos:payment:card-tendered-input", panel.getTenderedEditor().getName());

        panel.activate(null, 88.0, "tx-card-1");
        verify(notifier).setStatus(true, true);

        PaymentInfo info = panel.executePayment();
        assertInstanceOf(PaymentInfoTicket.class, info);
        assertEquals(88.0, info.getTotal(), 0.0001);
        assertEquals("card", info.getName());
    }

    @Test
    @DisplayName("Should initialize JPaymentMagcard layout, URN, and handle missing gateway")
    void shouldVerifyJPaymentMagcard() {
        AppView appView = mock(AppView.class);
        AppConfig config = mock(AppConfig.class);
        when(appView.getProperties()).thenReturn(config);
        when(config.getProperty("payment.gateway")).thenReturn("Not defined");

        JPaymentNotifier notifier = mock(JPaymentNotifier.class);
        JPaymentMagcard panel = new JPaymentMagcard(appView, notifier);

        assertSame(panel, panel.getComponent());
        assertEquals("kriolos:payment:magcard-panel", panel.getName());
        assertEquals("kriolos:payment:magcard-message", panel.getMessageLabel().getName());
        assertNull(panel.getCardPanel());

        panel.activate(null, 55.0, "tx-mag-1");
        verify(notifier).setStatus(false, false);
        assertNotNull(panel.getMessageLabel().getText());
    }

    @Test
    @DisplayName("Should initialize JPaymentVoucher layout, URNs, and select available voucher")
    void shouldVerifyJPaymentVoucher() throws BasicException {
        AppView appView = mock(AppView.class);
        JPaymentNotifier notifier = mock(JPaymentNotifier.class);
        VoucherService voucherService = mock(VoucherService.class);

        VoucherInfo voucher = new VoucherInfo("v-10", "VCH-010", "c-10", "Carol", 35.0, VoucherInfo.VOUCHER_STATUS_AVAILABLE);
        when(voucherService.getVoucherList()).thenReturn(new ArrayList<>(List.of(voucher)));
        when(voucherService.getVoucher("v-10")).thenReturn(voucher);

        JPaymentVoucher panel = new JPaymentVoucher(appView, notifier, "voucherin", voucherService);

        assertSame(panel, panel.getComponent());
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals("kriolos:payment:voucher-panel", panel.getName());
        assertEquals("kriolos:payment:voucher-combo", panel.getVoucherComboBox().getName());
        assertEquals("kriolos:payment:voucher-value", panel.getVoucherValueLabel().getName());
        assertEquals("kriolos:payment:voucher-customer-name", panel.getCustomerNameLabel().getName());
        assertEquals("kriolos:payment:voucher-status", panel.getVoucherStatusLabel().getName());
        assertEquals("kriolos:payment:voucher-keys", panel.getKeypadPanel().getName());
        assertEquals("kriolos:payment:voucher-tendered-input", panel.getMoneyEditor().getName());

        panel.activate(null, 35.0, "tx-vch-1");
        panel.getVoucherComboBox().setSelectedIndex(0);

        assertEquals("Carol", panel.getCustomerNameLabel().getText());

        PaymentInfo info = panel.executePayment();
        assertInstanceOf(PaymentInfoTicket.class, info);
        assertEquals(35.0, info.getTotal(), 0.0001);
        assertEquals("VCH-010", info.getVoucher());
    }
}
