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
 * Programmatic Swing payment panel for refund transactions.
 */
public class JPaymentRefund extends JPanel implements JPaymentInterface {

    @Serial
    private static final long serialVersionUID = 1L;

    private final JPaymentNotifier paymentNotifier;
    private double m_dTotal;
    private final String paymentMethod;
    private JLabel jLabel1;

    /**
     * Creates new programmatic JPaymentRefund panel.
     *
     * @param notifier      Payment status notifier
     * @param paymentMethod literal identifier of the payment strategy used
     */
    public JPaymentRefund(JPaymentNotifier notifier, String paymentMethod) {
        this.paymentNotifier = notifier;
        this.paymentMethod = paymentMethod;
        initComponents();
        initDomainAdapters();
    }

    private void initDomainAdapters() {
        setName("kriolos:payment:refund-panel");
        jLabel1.setName("kriolos:payment:refund-message");
    }

    @Override
    public void activate(CustomerInfoExt customerext, double dTotal, String transID) {
        m_dTotal = dTotal;
        paymentNotifier.setStatus(true, true);
    }

    @Override
    public PaymentInfo executePayment() {
        return new PaymentInfoTicket(m_dTotal, paymentMethod);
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

        jLabel1 = new JLabel(AppLocal.getIntString("message.paymentcashneg"));
        jLabel1.setFont(jLabel1.getFont().deriveFont(jLabel1.getFont().getStyle() | Font.BOLD, jLabel1.getFont().getSize() + 5));
        jLabel1.setHorizontalAlignment(SwingConstants.CENTER);
        add(jLabel1, BorderLayout.CENTER);
    }
}
