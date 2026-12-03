//    KriolOS POS
//    Copyright (c) 2019-2023 KriolOS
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
import com.openbravo.basic.AppLocal;
import com.openbravo.pos.panels.AppView;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.GroupLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 *
 * @author adrianromero
 */
public class JPaymentMagcard extends javax.swing.JPanel implements JPaymentInterface {
    private static final long serialVersionUID = 1L;

    private PaymentPanel m_cardpanel;
    private final PaymentGateway m_paymentgateway;
    private final JPaymentNotifier m_notifier;
    private String transaction;

    /**
     * Creates new form JPaymentMagcard
     *
     * @param app
     * @param notifier
     */
    public JPaymentMagcard(AppView app, JPaymentNotifier notifier) {

        initComponents();

        m_notifier = notifier;

        m_paymentgateway = PaymentGatewayFac.getPaymentGateway(app.getProperties());

        if (m_paymentgateway == null) {
            jlblMessage.setText(AppLocal.getIntString("message.nopaymentgateway"));
        } else {
            // Se van a poder efectuar pagos con tarjeta
            m_cardpanel = PaymentPanelFactory.getPaymentPanel(app.getProperties().getProperty("payment.magcardreader"), notifier);
            add(m_cardpanel.getComponent(), BorderLayout.CENTER);
            jlblMessage.setText(null);
            // jlblMessage.setText(AppLocal.getIntString("message.nocardreader"));
        }
    }

    /**
     *
     * @param customerext
     * @param dTotal
     * @param transID
     */
    @Override
    public void activate(CustomerInfoExt customerext, double dTotal, String transID) {
        this.transaction = transID;

        if (m_cardpanel == null) {
            jlblMessage.setText(AppLocal.getIntString("message.nopaymentgateway"));
            m_notifier.setStatus(false, false);
        } else {
            jlblMessage.setText(null);
            m_cardpanel.activate(transaction, dTotal);
        }
    }

    /**
     *
     * @return
     */
    @Override
    public PaymentInfo executePayment() {

        jlblMessage.setText(null);

        PaymentInfoMagcard payinfo = m_cardpanel.getPaymentInfoMagcard();

        m_paymentgateway.execute(payinfo);
        if (payinfo.isPaymentOK()) {
            return payinfo;
        } else {
            jlblMessage.setText(payinfo.getMessage());
            return null;
        }
    }

    /**
     *
     * @return
     */
    @Override
    public Component getComponent() {
        return this;
    }

    /**
     *
     * @param transid
     */
    public void setTransaction(String transid) {
        transaction = transid;
    }

    private JPanel jPanel1;
    private JLabel jlblMessage;

    JLabel getMessageLabel() {
        return jlblMessage;
    }

    PaymentPanel getCardPanel() {
        return m_cardpanel;
    }

    private void initComponents() {
        jPanel1 = new JPanel();
        jlblMessage = new JLabel();

        setName("kriolos:payment:magcard-panel");
        setMinimumSize(new Dimension(300, 40));
        setPreferredSize(new Dimension(500, 50));

        jPanel1.setFont(new Font("Arial", Font.PLAIN, 12));
        jPanel1.setMinimumSize(new Dimension(290, 35));
        jPanel1.setPreferredSize(new Dimension(500, 45));

        jlblMessage.setName("kriolos:payment:magcard-message");
        jlblMessage.setFont(new Font("Arial", Font.PLAIN, 18));
        jlblMessage.setHorizontalAlignment(SwingConstants.CENTER);

        GroupLayout jPanel1Layout = new GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
                jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(jPanel1Layout.createSequentialGroup()
                                .addContainerGap()
                                .addComponent(jlblMessage, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        jPanel1Layout.setVerticalGroup(
                jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(jPanel1Layout.createSequentialGroup()
                                .addComponent(jlblMessage, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addContainerGap())
        );

        add(jPanel1);
    }

}
