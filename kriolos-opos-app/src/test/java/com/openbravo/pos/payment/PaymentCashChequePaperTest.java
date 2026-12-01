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
import com.openbravo.pos.panels.AppView;
import com.openbravo.pos.resources.ResourceService;
import com.openbravo.pos.voucher.VoucherInfo;
import com.openbravo.pos.voucher.VoucherService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.BorderLayout;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Headless unit tests for {@link JPaymentCashPos}, {@link JPaymentCheque}, and {@link JPaymentPaper}.
 */
class PaymentCashChequePaperTest {

    @Test
    @DisplayName("Should initialize JPaymentCashPos layout, URNs, and calculate cash tendered and change")
    void shouldVerifyJPaymentCashPos() {
        JPaymentNotifier notifier = mock(JPaymentNotifier.class);
        ResourceService resourceService = mock(ResourceService.class);
        when(resourceService.getResourceAsXML("payment.cash")).thenReturn(null);

        JPaymentCashPos panel = new JPaymentCashPos(notifier, resourceService);

        assertSame(panel, panel.getComponent());
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals("kriolos:payment:cash-pos-panel", panel.getName());
        assertEquals("kriolos:payment:cash-pos-tendered-amount", panel.getTenderedLabel().getName());
        assertEquals("kriolos:payment:cash-pos-change-amount", panel.getChangeLabel().getName());
        assertEquals("kriolos:payment:cash-pos-keys", panel.getEditorKeys().getName());
        assertEquals("kriolos:payment:cash-pos-tendered-input", panel.getTenderedEditor().getName());
        assertEquals("kriolos:payment:cash-pos-denominations", panel.getDenominationsPanel().getName());

        panel.activate(null, 25.0, "tx-cash-1");
        verify(notifier).setStatus(true, true);

        when(resourceService.getResourceAsImage("cash"))
                .thenReturn(new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB));
        panel.new ScriptPaymentCash(resourceService).addButton("cash", 30.0);
        assertEquals(1, panel.getDenominationsPanel().getComponentCount());
        ((javax.swing.JButton) panel.getDenominationsPanel().getComponent(0)).doClick();

        PaymentInfo info = panel.executePayment();
        assertInstanceOf(PaymentInfoCash.class, info);
        assertEquals(25.0, info.getTotal(), 0.0001);
        assertEquals(30.0, info.getPaid(), 0.0001);
        assertNotNull(panel.getChangeLabel().getText());
    }

    @Test
    @DisplayName("Should initialize JPaymentCheque layout, URNs, and validate cheque amount")
    void shouldVerifyJPaymentCheque() {
        JPaymentNotifier notifier = mock(JPaymentNotifier.class);
        JPaymentCheque panel = new JPaymentCheque(notifier);

        assertSame(panel, panel.getComponent());
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals("kriolos:payment:cheque-panel", panel.getName());
        assertEquals("kriolos:payment:cheque-amount", panel.getAmountLabel().getName());
        assertEquals("kriolos:payment:cheque-keys", panel.getEditorKeys().getName());
        assertEquals("kriolos:payment:cheque-tendered-input", panel.getTenderedEditor().getName());

        panel.activate(null, 50.0, "tx-cheque-1");
        verify(notifier).setStatus(true, true);

        PaymentInfo info = panel.executePayment();
        assertInstanceOf(PaymentInfoTicket.class, info);
        assertEquals(50.0, info.getTotal(), 0.0001);
        assertEquals("cheque", info.getName());
    }

    @Test
    @DisplayName("Should initialize JPaymentPaper layout, URNs, and populate voucher list")
    void shouldVerifyJPaymentPaper() throws BasicException {
        AppView appView = mock(AppView.class);
        JPaymentNotifier notifier = mock(JPaymentNotifier.class);
        VoucherService voucherService = mock(VoucherService.class);

        VoucherInfo voucher = new VoucherInfo("v-1", "VCH-001", "c-1", "Alice", 20.0, VoucherInfo.VOUCHER_STATUS_AVAILABLE);
        when(voucherService.getVoucherList()).thenReturn(new ArrayList<>(List.of(voucher)));
        when(voucherService.getVoucher("v-1")).thenReturn(voucher);

        JPaymentPaper panel = new JPaymentPaper(appView, notifier, "paperin", voucherService);

        assertSame(panel, panel.getComponent());
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals("kriolos:payment:paper-panel", panel.getName());
        assertEquals("kriolos:payment:paper-voucher-combo", panel.getVoucherComboBox().getName());
        assertEquals("kriolos:payment:paper-amount", panel.getAmountLabel().getName());
        assertEquals("kriolos:payment:paper-customer-name", panel.getCustomerNameLabel().getName());
        assertEquals("kriolos:payment:paper-keys", panel.getEditorKeys().getName());
        assertEquals("kriolos:payment:paper-tendered-input", panel.getTenderedEditor().getName());
        assertEquals(2, panel.getVoucherComboBox().getItemCount());

        panel.activate(null, 20.0, "tx-paper-1");
        verify(notifier).setStatus(true, true);

        panel.getVoucherComboBox().setSelectedIndex(1);
        assertEquals("Alice", panel.getCustomerNameLabel().getText());

        PaymentInfo info = panel.executePayment();
        assertInstanceOf(PaymentInfoTicket.class, info);
        assertEquals(20.0, info.getTotal(), 0.0001);
        assertEquals("VCH-001", info.getVoucher());
    }
}
