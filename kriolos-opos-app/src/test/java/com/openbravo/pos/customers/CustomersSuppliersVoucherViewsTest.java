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

package com.openbravo.pos.customers;

import com.openbravo.data.user.DirtyManager;
import com.openbravo.pos.suppliers.SuppliersView;
import com.openbravo.pos.voucher.VoucherEditor;
import com.openbravo.pos.voucher.VoucherService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.BorderLayout;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Headless unit tests for {@link CustomersPayment}, {@link CustomersView},
 * {@link SuppliersView}, and {@link VoucherEditor}.
 */
class CustomersSuppliersVoucherViewsTest {

    @Test
    @DisplayName("Should initialize CustomersPayment layout, URNs, and controls")
    void shouldVerifyCustomersPayment() {
        CustomersPayment panel = new CustomersPayment();

        assertSame(panel, panel.getComponent());
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals("kriolos:customers:payment-panel", panel.getName());
        assertEquals("kriolos:customers:payment-find-button", panel.getFindCustomerButton().getName());
        assertEquals("kriolos:customers:payment-pay-button", panel.getPayButton().getName());
        assertEquals("kriolos:customers:payment-prepay-button", panel.getPrePayButton().getName());
        assertEquals("kriolos:customers:payment-name", panel.getCustomerNameField().getName());
        assertEquals("kriolos:customers:payment-keys", panel.getEditorKeys().getName());
    }

    @Test
    @DisplayName("Should initialize CustomersView and SuppliersView with Rule 7.2 URNs")
    void shouldVerifyCustomersAndSuppliersViewUrns() {
        DirtyManager dirty = new DirtyManager();

        CustomersView customersView = new CustomersView((CustomerService) null, null, dirty);
        assertEquals("kriolos:customers:customers-view", customersView.getName());

        SuppliersView suppliersView = new SuppliersView(dirty);
        assertEquals("kriolos:suppliers:suppliers-view", suppliersView.getName());
    }

    @Test
    @DisplayName("Should initialize VoucherEditor layout, URNs, and validation")
    void shouldVerifyVoucherEditor() {
        DirtyManager dirty = new DirtyManager();
        VoucherService voucherService = mock(VoucherService.class);
        VoucherEditor editor = new VoucherEditor(dirty, null, voucherService);

        assertSame(editor, editor.getComponent());
        assertEquals("kriolos:voucher:voucher-editor", editor.getName());
        assertEquals("kriolos:voucher:voucher-number", editor.getVoucherNumberField().getName());
        assertEquals("kriolos:voucher:voucher-customer", editor.getCustomerField().getName());
        assertEquals("kriolos:voucher:voucher-amount", editor.getAmountField().getName());
        assertEquals("kriolos:voucher:voucher-status", editor.getStatusField().getName());

        editor.writeValueInsert();
        assertFalse(editor.isDataValid());
    }
}
