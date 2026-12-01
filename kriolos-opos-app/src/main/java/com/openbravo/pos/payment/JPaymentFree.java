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

import com.openbravo.basic.AppLocal;
import com.openbravo.pos.customers.CustomerInfoExt;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.io.Serial;

/**
 * Programmatic Swing payment panel for free/zero-cost transactions.
 */
public class JPaymentFree extends JPanel implements JPaymentInterface {

    @Serial
    private static final long serialVersionUID = 1L;

    private double m_dTotal;
    private final JPaymentNotifier m_notifier;
    private JLabel jLabel1;

    public JPaymentFree(JPaymentNotifier notifier) {
        m_notifier = notifier;
        initComponents();
        initDomainAdapters();
    }

    private void initDomainAdapters() {
        setName("kriolos:payment:free-panel");
        jLabel1.setName("kriolos:payment:free-message");
    }

    @Override
    public void activate(CustomerInfoExt customerext, double dTotal, String transID) {
        m_dTotal = dTotal;
        m_notifier.setStatus(true, true);
    }

    @Override
    public PaymentInfo executePayment() {
        return new PaymentInfoFree(m_dTotal);
    }

    @Override
    public Component getComponent() {
        return this;
    }

    public JLabel getMessageLabel() {
        return jLabel1;
    }

    private void initComponents() {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        jLabel1 = new JLabel(AppLocal.getIntString("message.paymentfree"));
        jLabel1.setFont(new Font("Arial", Font.BOLD, 36));
        jLabel1.setHorizontalAlignment(SwingConstants.CENTER);
        add(jLabel1, BorderLayout.CENTER);
    }
}
