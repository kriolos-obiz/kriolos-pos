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

import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.ComboBoxValModel;
import com.openbravo.format.Formats;
import com.openbravo.pos.customers.CustomerInfoExt;
import com.openbravo.basic.AppLocal;
import com.openbravo.editor.JEditorCurrencyPositive;
import com.openbravo.editor.JEditorKeys;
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
public class JPaymentPaper extends javax.swing.JPanel implements JPaymentInterface {
    private static final long serialVersionUID = 1L;
    
    private static final Logger LOGGER = Logger.getLogger(JPaymentPaper.class.getName());

    private final JPaymentNotifier paymentNotifier;

    private VoucherService voucherService;
    private ComboBoxValModel<Object> voucherComboBoxValModel;

    private double totalPayed;
    private double totalToPay;
    private final String paymentMethod; 
    private String voucherNumber;

    /**
     * Creates new form JPaymentTicket
     *
     * @param app
     * @param notifier
     * @param paymentMethod
     */
    public JPaymentPaper(AppView app, JPaymentNotifier notifier, String paymentMethod) {
        this(app, notifier, paymentMethod, null);
    }

    public JPaymentPaper(AppView app, JPaymentNotifier notifier, String paymentMethod, VoucherService voucherService) {
        this.paymentNotifier = notifier;
        this.paymentMethod = paymentMethod;
        this.totalToPay = 0.0;
        this.voucherService = voucherService != null ? voucherService : app.getBean(VoucherService.class);

        init();

        this.m_jTendered.addPropertyChangeListener("Edition", new RecalculateState());
        this.m_jTendered.addEditorKeys(m_jKeys);
    }

    private void init() {

        try {
            initComponents();

            voucherComboBoxValModel = new ComboBoxValModel<>();
            List<VoucherInfo> voucherList = voucherService.getVoucherList();
            voucherList.add(0, null);

            voucherComboBoxValModel = new ComboBoxValModel<>(voucherList);
            m_jVoucher.setModel(voucherComboBoxValModel);

            webLblcustomerName.setText(null);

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
        m_jTendered.reset();
        m_jKeys.setEnabled(false);
        m_jTendered.setEnabled(false);

        printState();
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
        try {
            String id = voucherComboBoxValModel.getSelectedKey().toString();
            VoucherInfo m_voucherInfo1 = voucherService.getVoucher(id);
            voucherNumber = m_voucherInfo1.getVoucherNumber();
        } catch (BasicException ex) {
            LOGGER.log(Level.WARNING, "Exeception on execute payment: ", ex);
        }
        
        return new PaymentInfoTicket(totalPayed, paymentMethod, voucherNumber);

    }

    private void printState() {

        Double tenderedValue = m_jTendered.getValue();
        if (tenderedValue == null) {
            totalPayed = totalToPay;
        } else {
            totalPayed = tenderedValue;
        }

        m_jMoneyEuros.setText(Formats.CURRENCY.formatValue(totalPayed));

        int iCompare = RoundUtils.compare(totalPayed, totalToPay);

        // it is allowed to pay more
        paymentNotifier.setStatus(totalPayed > 0.0, iCompare >= 0);
    }

    private class RecalculateState implements PropertyChangeListener {

        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            printState();
        }
    }

    private JLabel jLabel1;
    private JLabel jLabel5;
    private JPanel jPanel1;
    private JPanel jPanel11;
    private JPanel jPanel12;
    private JPanel jPanel4;
    private JEditorKeys m_jKeys;
    private JLabel m_jMoneyEuros;
    private JEditorCurrencyPositive m_jTendered;
    private JComboBox<Object> m_jVoucher;
    private JLabel voucherID;
    private JLabel webLblCustomer;
    private JLabel webLblcustomerName;

    JComboBox<Object> getVoucherComboBox() {
        return m_jVoucher;
    }

    JLabel getAmountLabel() {
        return m_jMoneyEuros;
    }

    JLabel getCustomerNameLabel() {
        return webLblcustomerName;
    }

    JEditorCurrencyPositive getTenderedEditor() {
        return m_jTendered;
    }

    JEditorKeys getEditorKeys() {
        return m_jKeys;
    }

    private void initComponents() {
        jPanel4 = new JPanel();
        jLabel5 = new JLabel();
        m_jVoucher = new JComboBox<>();
        jLabel1 = new JLabel();
        m_jMoneyEuros = new JLabel();
        webLblCustomer = new JLabel();
        webLblcustomerName = new JLabel();
        voucherID = new JLabel();
        jPanel11 = new JPanel();
        jPanel12 = new JPanel();
        m_jKeys = new JEditorKeys();
        jPanel1 = new JPanel();
        m_jTendered = new JEditorCurrencyPositive();

        setName("kriolos:payment:paper-panel");
        setLayout(new BorderLayout());

        jLabel5.setFont(jLabel5.getFont());
        jLabel5.setLabelFor(m_jVoucher);
        jLabel5.setText(AppLocal.getIntString("label.voucher"));
        jLabel5.setPreferredSize(new Dimension(100, 30));

        m_jVoucher.setName("kriolos:payment:paper-voucher-combo");
        m_jVoucher.setFont(new Font("Arial", Font.PLAIN, 14));
        m_jVoucher.setPreferredSize(new Dimension(180, 30));
        m_jVoucher.addActionListener(evt -> onVoucherSelected());

        jLabel1.setFont(jLabel1.getFont());
        jLabel1.setText(AppLocal.getIntString("label.voucherValue"));
        jLabel1.setPreferredSize(new Dimension(100, 30));

        m_jMoneyEuros.setName("kriolos:payment:paper-amount");
        m_jMoneyEuros.setBackground(new Color(248, 248, 248));
        m_jMoneyEuros.setFont(m_jMoneyEuros.getFont());
        m_jMoneyEuros.setHorizontalAlignment(SwingConstants.RIGHT);
        m_jMoneyEuros.setAlignmentX(0.5F);
        m_jMoneyEuros.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UIManager.getDefaults().getColor("Button.darkShadow")),
                BorderFactory.createEmptyBorder(1, 4, 1, 4)));
        m_jMoneyEuros.setOpaque(true);
        m_jMoneyEuros.setPreferredSize(new Dimension(180, 30));

        webLblCustomer.setText(AppLocal.getIntString("label.customer"));
        webLblCustomer.setToolTipText("");
        webLblCustomer.setFont(webLblCustomer.getFont());
        webLblCustomer.setPreferredSize(new Dimension(100, 30));

        webLblcustomerName.setName("kriolos:payment:paper-customer-name");
        webLblcustomerName.setFont(new Font("Arial", Font.PLAIN, 14));
        webLblcustomerName.setText(AppLocal.getIntString("label.customer"));
        webLblcustomerName.setToolTipText("");
        webLblcustomerName.setPreferredSize(new Dimension(100, 30));

        voucherID.setName("kriolos:payment:paper-voucher-id");
        voucherID.setFont(new Font("Arial", Font.PLAIN, 14));
        voucherID.setText(AppLocal.getIntString("label.customer"));
        voucherID.setToolTipText("");
        voucherID.setPreferredSize(new Dimension(100, 30));

        GroupLayout jPanel4Layout = new GroupLayout(jPanel4);
        jPanel4.setLayout(jPanel4Layout);
        jPanel4Layout.setHorizontalGroup(
                jPanel4Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(jPanel4Layout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(jPanel4Layout.createParallelGroup(GroupLayout.Alignment.TRAILING)
                                        .addGroup(jPanel4Layout.createSequentialGroup()
                                                .addComponent(webLblCustomer, GroupLayout.PREFERRED_SIZE, 106, GroupLayout.PREFERRED_SIZE)
                                                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                                .addGroup(jPanel4Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                                        .addComponent(voucherID, GroupLayout.PREFERRED_SIZE, 172, GroupLayout.PREFERRED_SIZE)
                                                        .addComponent(webLblcustomerName, GroupLayout.PREFERRED_SIZE, 172, GroupLayout.PREFERRED_SIZE)))
                                        .addGroup(jPanel4Layout.createSequentialGroup()
                                                .addGroup(jPanel4Layout.createParallelGroup(GroupLayout.Alignment.TRAILING, false)
                                                        .addComponent(jLabel1, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                                        .addComponent(jLabel5, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                                                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                                .addGroup(jPanel4Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                                        .addComponent(m_jVoucher, GroupLayout.PREFERRED_SIZE, 174, GroupLayout.PREFERRED_SIZE)
                                                        .addComponent(m_jMoneyEuros, GroupLayout.PREFERRED_SIZE, 172, GroupLayout.PREFERRED_SIZE))
                                                .addGap(4, 4, 4)))
                                .addContainerGap(GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        jPanel4Layout.setVerticalGroup(
                jPanel4Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(jPanel4Layout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(jPanel4Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                        .addComponent(jLabel5, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(m_jVoucher, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                .addGap(18, 18, 18)
                                .addGroup(jPanel4Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                        .addComponent(jLabel1, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(m_jMoneyEuros, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                .addGap(18, 18, 18)
                                .addGroup(jPanel4Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                        .addComponent(webLblCustomer, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(webLblcustomerName, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                .addGap(18, 18, 18)
                                .addComponent(voucherID, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addGap(197, 197, 197))
        );

        add(jPanel4, BorderLayout.CENTER);

        jPanel11.setLayout(new BorderLayout());

        jPanel12.setLayout(new BoxLayout(jPanel12, BoxLayout.Y_AXIS));
        m_jKeys.setName("kriolos:payment:paper-keys");
        jPanel12.add(m_jKeys);

        jPanel1.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        jPanel1.setLayout(new BorderLayout());
        m_jTendered.setName("kriolos:payment:paper-tendered-input");
        jPanel1.add(m_jTendered, BorderLayout.PAGE_START);

        jPanel12.add(jPanel1);

        jPanel11.add(jPanel12, BorderLayout.NORTH);

        add(jPanel11, BorderLayout.EAST);
    }

    private void onVoucherSelected() {
        if (voucherComboBoxValModel.getSelectedKey() != null) {
            try {
                String id = voucherComboBoxValModel.getSelectedKey().toString();
                VoucherInfo m_voucherInfo = voucherService.getVoucher(id);

                if (m_voucherInfo != null) {
                    m_jTendered.setDoubleValue(m_voucherInfo.getAmount());
                    m_jMoneyEuros.setText(Formats.CURRENCY.formatValue(m_voucherInfo.getAmount()));

                    webLblcustomerName.setText(m_voucherInfo.getCustomerName());

                    printState();
                }
            } catch (BasicException ex) {
                LOGGER.log(Level.WARNING, "Exeception on select voucher: ", ex);
            }
        }
    }

}
