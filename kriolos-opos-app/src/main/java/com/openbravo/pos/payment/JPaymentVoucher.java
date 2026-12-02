//    KriolOS POS
//    Copyright (c) 2019-2023 KriolOS.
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
import com.openbravo.data.gui.ComboBoxValModel;
import com.openbravo.editor.JEditorCurrencyPositive;
import com.openbravo.editor.JEditorKeys;
import com.openbravo.format.Formats;
import com.openbravo.pos.customers.CustomerInfoExt;
import com.openbravo.basic.AppLocal;
import com.openbravo.pos.panels.AppView;
import com.openbravo.util.RoundUtils;
import com.openbravo.pos.voucher.VoucherInfo;
import com.openbravo.pos.voucher.VoucherService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.GroupLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.LayoutStyle;
import javax.swing.SwingConstants;
import javax.swing.UIManager;

/**
 *
 * @author JG uniCenta
 */
public class JPaymentVoucher extends javax.swing.JPanel implements JPaymentInterface {
    private static final long serialVersionUID = 1L;
    
    private static final Logger LOGGER = Logger.getLogger(JPaymentVoucher.class.getName());

    private final JPaymentNotifier paymentNotifier;

    private VoucherService voucherService;
    private ComboBoxValModel<Object> m_VoucherModel;

    private double voucherAmount;
    private double totalToPay;

    private final String voucherType; // "voucherin", "voucherout"
    private String voucherNumber;

    /**
     * Creates new form JPaymentTicket
     *
     * @param app
     * @param notifier
     * @param voucherType should be "voucherin", "voucherout"
     */
    public JPaymentVoucher(AppView app, JPaymentNotifier notifier, String voucherType) {
        this(app, notifier, voucherType, null);
    }

    public JPaymentVoucher(AppView app, JPaymentNotifier notifier, String voucherType, VoucherService voucherService) {
        this.paymentNotifier = notifier;
        this.voucherType = voucherType;
        this.voucherAmount = 0.0;
        this.totalToPay = 0.0;
        this.voucherService = voucherService != null ? voucherService : app.getBean(VoucherService.class);

        init();

        this.moneyEditor.addPropertyChangeListener("Edition", new RecalculateState());
    }

    private void init() {

        try {
            initComponents();

            List<VoucherInfo> voucherList = voucherService.getVoucherList();

            m_VoucherModel = new ComboBoxValModel<>(voucherList);
            vouchersComboBox.setModel(m_VoucherModel);

            customerName.setText(null);

        } catch (BasicException ex) {
            LOGGER.log(Level.WARNING, "Exeception on init: ", ex);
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

        totalToPay = dTotal;
        moneyEditor.reset();
        keypadPanel.setEnabled(false);
        moneyEditor.setEnabled(false);

        setStates(null);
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
     * @return
     */
    @Override
    public PaymentInfo executePayment() {
        return new PaymentInfoTicket(voucherAmount, voucherType, voucherNumber);

    }

    private class RecalculateState implements PropertyChangeListener {

        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            int iCompare = RoundUtils.compare(voucherAmount, totalToPay);
            paymentNotifier.setStatus(voucherAmount > 0.0, iCompare >= 0);
        }
    }

    private void setStates(VoucherInfo voucherInfo) {

        cleanStates();
        if (voucherInfo != null) {
            if (VoucherInfo.VOUCHER_STATUS_AVAILABLE.equals(voucherInfo.getStatus())) {

                voucherAmount = voucherInfo.getAmount();
                moneyEditor.setDoubleValue(voucherAmount);
                voucherValue.setText(Formats.CURRENCY.formatValue(voucherAmount));
                customerName.setText(voucherInfo.getCustomerName());
                voucherNumber = voucherInfo.getVoucherNumber();
                voucherStatus.setText(voucherInfo.printStatus());
            } else if (VoucherInfo.VOUCHER_STATUS_REDEEMED.equals(voucherInfo.getStatus())) {
                voucherStatus.setText(voucherInfo.printStatus());
            }
        }
    }

    private void cleanStates() {
        voucherNumber = null;
        voucherAmount = 0.0;
        voucherValue.setText(null);
        moneyEditor.setDoubleValue(null);
        customerName.setText(null);
        voucherStatus.setText(null);
    }

    private JLabel customerName;
    private JLabel jLabel1;
    private JLabel jLabel5;
    private JLabel jLabel6;
    private JPanel jPanel1;
    private JPanel jPanel11;
    private JPanel jPanel12;
    private JPanel jPanel4;
    private JEditorKeys keypadPanel;
    private JEditorCurrencyPositive moneyEditor;
    private JLabel voucherStatus;
    private JLabel voucherValue;
    private JComboBox<Object> vouchersComboBox;
    private JLabel webLblCustomer;

    JComboBox<Object> getVoucherComboBox() {
        return vouchersComboBox;
    }

    JLabel getVoucherValueLabel() {
        return voucherValue;
    }

    JLabel getCustomerNameLabel() {
        return customerName;
    }

    JLabel getVoucherStatusLabel() {
        return voucherStatus;
    }

    JEditorKeys getKeypadPanel() {
        return keypadPanel;
    }

    JEditorCurrencyPositive getMoneyEditor() {
        return moneyEditor;
    }

    private void initComponents() {
        jPanel4 = new JPanel();
        jLabel5 = new JLabel();
        vouchersComboBox = new JComboBox<>();
        jLabel1 = new JLabel();
        voucherValue = new JLabel();
        webLblCustomer = new JLabel();
        customerName = new JLabel();
        voucherStatus = new JLabel();
        jLabel6 = new JLabel();
        jPanel11 = new JPanel();
        jPanel12 = new JPanel();
        keypadPanel = new JEditorKeys();
        jPanel1 = new JPanel();
        moneyEditor = new JEditorCurrencyPositive();

        setName("kriolos:payment:voucher-panel");
        setLayout(new BorderLayout());

        jLabel5.setFont(jLabel5.getFont());
        jLabel5.setLabelFor(vouchersComboBox);
        jLabel5.setText(AppLocal.getIntString("label.voucher"));
        jLabel5.setPreferredSize(new Dimension(100, 30));

        vouchersComboBox.setName("kriolos:payment:voucher-combo");
        vouchersComboBox.setFont(new Font("Arial", Font.PLAIN, 14));
        vouchersComboBox.setPreferredSize(new Dimension(180, 30));
        vouchersComboBox.addActionListener(evt -> onVoucherSelected());

        jLabel1.setFont(jLabel1.getFont());
        jLabel1.setLabelFor(voucherStatus);
        jLabel1.setText(AppLocal.getIntString("label.voucherValue"));
        jLabel1.setPreferredSize(new Dimension(100, 30));

        voucherValue.setName("kriolos:payment:voucher-value");
        voucherValue.setBackground(new Color(248, 248, 248));
        voucherValue.setFont(new Font("Arial", Font.BOLD, 18));
        voucherValue.setHorizontalAlignment(SwingConstants.RIGHT);
        voucherValue.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UIManager.getDefaults().getColor("Button.darkShadow")),
                BorderFactory.createEmptyBorder(1, 4, 1, 4)));
        voucherValue.setOpaque(true);
        voucherValue.setPreferredSize(new Dimension(180, 30));

        webLblCustomer.setFont(webLblCustomer.getFont());
        webLblCustomer.setLabelFor(customerName);
        webLblCustomer.setText(AppLocal.getIntString("label.customer"));
        webLblCustomer.setToolTipText(AppLocal.getIntString("label.customer"));
        webLblCustomer.setPreferredSize(new Dimension(100, 30));

        customerName.setName("kriolos:payment:voucher-customer-name");
        customerName.setFont(new Font("Arial", Font.PLAIN, 14));
        customerName.setText(AppLocal.getIntString("label.customer"));
        customerName.setToolTipText("");
        customerName.setPreferredSize(new Dimension(100, 30));

        voucherStatus.setName("kriolos:payment:voucher-status");
        voucherStatus.setFont(new Font("Arial", Font.PLAIN, 14));
        voucherStatus.setText(AppLocal.getIntString("label.voucherStatus"));
        voucherStatus.setToolTipText("");
        voucherStatus.setPreferredSize(new Dimension(100, 30));

        jLabel6.setFont(jLabel6.getFont());
        jLabel6.setLabelFor(voucherStatus);
        jLabel6.setText(AppLocal.getIntString("label.voucherStatus"));
        jLabel6.setPreferredSize(new Dimension(100, 30));

        GroupLayout jPanel4Layout = new GroupLayout(jPanel4);
        jPanel4.setLayout(jPanel4Layout);
        jPanel4Layout.setHorizontalGroup(
                jPanel4Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(jPanel4Layout.createSequentialGroup()
                                .addContainerGap()
                                .addComponent(webLblCustomer, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(customerName, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                        .addGroup(jPanel4Layout.createSequentialGroup()
                                .addGap(10, 10, 10)
                                .addComponent(jLabel1, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(voucherValue, GroupLayout.PREFERRED_SIZE, 0, Short.MAX_VALUE)
                                .addContainerGap())
                        .addGroup(jPanel4Layout.createSequentialGroup()
                                .addContainerGap()
                                .addComponent(jLabel5, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(vouchersComboBox, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addGap(0, 2, Short.MAX_VALUE))
                        .addGroup(jPanel4Layout.createSequentialGroup()
                                .addContainerGap()
                                .addComponent(jLabel6, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(voucherStatus, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        jPanel4Layout.setVerticalGroup(
                jPanel4Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(jPanel4Layout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(jPanel4Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                        .addComponent(jLabel5, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(vouchersComboBox, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                .addGroup(jPanel4Layout.createParallelGroup(GroupLayout.Alignment.TRAILING)
                                        .addComponent(jLabel6, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(voucherStatus, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                .addGroup(jPanel4Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                        .addComponent(jLabel1, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(voucherValue, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                .addGroup(jPanel4Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                        .addComponent(webLblCustomer, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(customerName, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                .addGap(245, 245, 245))
        );

        add(jPanel4, BorderLayout.CENTER);

        jPanel11.setLayout(new BorderLayout());

        jPanel12.setLayout(new BoxLayout(jPanel12, BoxLayout.Y_AXIS));
        keypadPanel.setName("kriolos:payment:voucher-keys");
        jPanel12.add(keypadPanel);

        jPanel1.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        jPanel1.setLayout(new BorderLayout());

        moneyEditor.setName("kriolos:payment:voucher-tendered-input");
        moneyEditor.setFont(new Font("Arial", Font.PLAIN, 12));
        moneyEditor.setPreferredSize(new Dimension(130, 30));
        jPanel1.add(moneyEditor, BorderLayout.CENTER);

        jPanel12.add(jPanel1);

        jPanel11.add(jPanel12, BorderLayout.NORTH);

        add(jPanel11, BorderLayout.EAST);
    }

    private void onVoucherSelected() {
        VoucherInfo m_voucherInfo = null;
        if (m_VoucherModel.getSelectedKey() != null) {
            try {
                String id = m_VoucherModel.getSelectedKey().toString();
                m_voucherInfo = voucherService.getVoucher(id);
            } catch (BasicException ex) {
                LOGGER.log(Level.WARNING, "Exeception on select voucher: ", ex);
            }
        }

        setStates(m_voucherInfo);
    }

}
