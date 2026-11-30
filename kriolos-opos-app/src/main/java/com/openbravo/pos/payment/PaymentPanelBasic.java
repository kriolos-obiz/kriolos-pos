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

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.io.Serial;

/**
 * Programmatic Swing payment panel for external card/gateway authorization.
 */
public class PaymentPanelBasic extends JPanel implements PaymentPanel {

    @Serial
    private static final long serialVersionUID = 1L;

    private double m_dTotal;
    private String m_sTransactionID;
    private final JPaymentNotifier m_notifier;
    private JLabel jLabel1;

    public PaymentPanelBasic(JPaymentNotifier notifier) {
        m_notifier = notifier;
        initComponents();
        initDomainAdapters();
    }

    private void initDomainAdapters() {
        setName("kriolos:payment:basic-panel");
        jLabel1.setName("kriolos:payment:basic-message");
    }

    @Override
    public JComponent getComponent() {
        return this;
    }

    @Override
    public void activate(String sTransaction, double dTotal) {
        m_sTransactionID = sTransaction;
        m_dTotal = dTotal;

        jLabel1.setText(m_dTotal > 0.0
                ? AppLocal.getIntString("message.paymentgatewayext")
                : AppLocal.getIntString("message.paymentgatewayextrefund"));

        m_notifier.setStatus(true, true);
    }

    @Override
    public PaymentInfoMagcard getPaymentInfoMagcard() {
        if (m_dTotal > 0.0) {
            return new PaymentInfoMagcard(
                    "", "", "", null, null, null, null, null,
                    m_sTransactionID, m_dTotal);
        } else {
            return new PaymentInfoMagcardRefund(
                    "", "", "", null, null, null, null, null,
                    m_sTransactionID, m_dTotal);
        }
    }

    public JLabel getMessageLabel() {
        return jLabel1;
    }

    private void initComponents() {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        jLabel1 = new JLabel();
        jLabel1.setHorizontalAlignment(SwingConstants.CENTER);
        add(jLabel1, BorderLayout.CENTER);
    }
}
