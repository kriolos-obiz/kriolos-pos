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
package com.openbravo.pos.customers;

import com.openbravo.pos.panels.JPanelView;
import com.openbravo.pos.sales.TicketLifecycleService;
import com.openbravo.pos.admin.DataLogicSystem;
import com.openbravo.pos.resources.ResourceService;
import com.openbravo.pos.panels.AppView;
import com.openbravo.pos.container.BeanFactoryApp;
import com.openbravo.pos.container.BeanFactoryException;
import com.openbravo.basic.AppLocal;
import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.MessageInf;
import com.openbravo.data.user.DirtyManager;
import com.openbravo.format.Formats;
import com.openbravo.pos.payment.JPaymentSelect;
import com.openbravo.pos.payment.JPaymentSelectCustomer;
import com.openbravo.pos.payment.PaymentInfo;
import com.openbravo.pos.payment.PaymentService;
import com.openbravo.pos.payment.PaymentServiceImpl;
import com.openbravo.pos.payment.PaymentInfoTicket;
import com.openbravo.pos.ticket.TicketParser;
import com.openbravo.pos.spi.hardware.printer.TicketPrinterException;
import com.openbravo.pos.scripting.ScriptEngine;
import com.openbravo.pos.scripting.ScriptException;
import com.openbravo.pos.scripting.ScriptFactory;
import com.openbravo.pos.sales.SaveTicketCommand;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.editor.JEditorCurrency;
import com.openbravo.editor.JEditorKeys;
import com.openbravo.editor.JEditorString;
import com.openbravo.util.RoundUtils;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.util.Date;
import java.util.List;
import javax.swing.BoxLayout;
import javax.swing.GroupLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.JTextField;
import javax.swing.LayoutStyle;
import javax.swing.SwingConstants;
import org.apache.commons.lang3.StringUtils;

/**
 *
 * @author adrianromero
 */
public class CustomersPayment extends javax.swing.JPanel implements JPanelView, BeanFactoryApp {

    private static final long serialVersionUID = 1L;

    private AppView app;
    private CustomerService customerService;
    @Deprecated
    private DataLogicCustomers dlcustomers;
    private TicketLifecycleService ticketLifecycleService;
    private ResourceService resourceService;
    @Deprecated
    private DataLogicSystem dlsystem;
    private TicketParser ttp;
    private JPaymentSelect paymentdialog;
    private PaymentService paymentService;

    private CustomerInfoExt customerext;
    private final DirtyManager dirty;

    public CustomersPayment() {

        initComponents();

        editorcard.addEditorKeys(m_jKeys);
        txtNotes.addEditorKeys(m_jKeys);
        txtPrePay.addEditorKeys(m_jKeys);

        dirty = new DirtyManager();
        txtNotes.addPropertyChangeListener("Text", dirty);
        txtPrePay.addPropertyChangeListener("Number", dirty);
    }

    @Override
    public void init(AppView app) throws BeanFactoryException {

        this.app = app;
        customerService = app.getBean(CustomerService.class);
        dlcustomers = (customerService instanceof DataLogicCustomers) ? (DataLogicCustomers) customerService : app.getBean(DataLogicCustomers.class);
        ticketLifecycleService = app.getBean(TicketLifecycleService.class);
        resourceService = app.getBean(ResourceService.class);
        dlsystem = (resourceService instanceof DataLogicSystem) ? (DataLogicSystem) resourceService : null;
        ttp = app.createTicketParser();
    }

    @Override
    public Object getBean() {
        return this;
    }

    @Override
    public String getTitle() {
        return AppLocal.getIntString("Menu.CustomersPayment");
    }

    @Override
    public void activate() throws BasicException {

        paymentService = new PaymentServiceImpl();
        paymentdialog = JPaymentSelectCustomer.getDialog(this);
        paymentdialog.init(app, paymentService);

        resetCustomer();

        editorcard.reset();
        editorcard.activate();
    }

    @Override
    public boolean deactivate() {
        if (dirty.isDirty()) {
            int res = JOptionPane.showConfirmDialog(this, AppLocal.getIntString("message.wannasave"),
                    AppLocal.getIntString("title.editor"),
                    JOptionPane.YES_NO_CANCEL_OPTION,
                    JOptionPane.QUESTION_MESSAGE);

            if (res == JOptionPane.YES_OPTION) {
                save();
                return true;
            } else {
                return res == JOptionPane.NO_OPTION;
            }
        } else {
            return true;
        }
    }

    /**
     *
     * @return
     */
    @Override
    public JComponent getComponent() {
        return this;
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    private void editCustomer(CustomerInfoExt customer) {

        customerext = customer;

        txtTaxId.setText(customer.getTaxid());
        txtName.setText(customer.getName());
        txtCard.setText(customer.getCard());
        txtNotes.reset();
        txtNotes.setText(customer.getNotes());
        txtMaxdebt.setText(Formats.CURRENCY.formatValue(customer.getMaxdebt()));
        txtCurdebt.setText(Formats.CURRENCY.formatValue(customer.getAccdebt()));
        txtCurdate.setText(Formats.TIMESTAMP.formatValue(customer.getCurdate()));
        txtPrePay.setValue(null);

        txtNotes.setEnabled(true);
        txtPrePay.setEnabled(true);

        dirty.setDirty(false);

        btnSave.setEnabled(true);
        btnPay.setEnabled(true);
        btnPay.setEnabled(enablePay());

        btnPrePay.setEnabled(true);

    }

    /**
     * Enable Pay only if Debt is more than 0.0
     *
     * @return true is pay is enabled, otherwich false
     */
    private boolean enablePay() {
        return customerext != null && customerext.getCurDebt() != null && customerext.getCurDebt() > 0.0;
    }

    private void resetCustomer() {

        customerext = null;

        txtTaxId.setText(null);
        txtName.setText(null);
        txtCard.setText(null);
        txtNotes.reset();
        txtMaxdebt.setText(null);
        txtCurdebt.setText(null);
        txtCurdate.setText(null);
        txtPrePay.setValue(null);

        txtNotes.setEnabled(false);
        txtPrePay.setEnabled(false);

        dirty.setDirty(false);

        btnSave.setEnabled(false);
        btnPay.setEnabled(false);
        btnPrePay.setEnabled(false);

    }

    private void readCustomer() {

        try {
            CustomerInfoExt customer = customerService.findCustomerInfoExtByCard(editorcard.getText());
            if (customer == null) {
                MessageInf msg = new MessageInf(MessageInf.SGN_WARNING,
                        AppLocal.getIntString("message.cannotfindcustomer"));
                msg.show(this);
            } else {
                editCustomer(customer);
            }

        } catch (BasicException ex) {
            MessageInf msg = new MessageInf(MessageInf.SGN_WARNING, AppLocal.getIntString("message.cannotfindcustomer"),
                    ex);
            msg.show(this);
        }

        editorcard.reset();
        editorcard.activate();
    }

    private void save() {

        customerext.setNotes(txtNotes.getText());
        customerext.setPrePay(txtPrePay.getText());

        try {
            customerService.updateCustomerExt(customerext);
            editCustomer(customerext);
        } catch (BasicException e) {
            MessageInf msg = new MessageInf(MessageInf.SGN_NOTICE, AppLocal.getIntString("message.nosave"), e);
            msg.show(this);
        }

    }

    private void printTicket(String resname, TicketInfo ticket, CustomerInfoExt customer) {

        String resource = (resourceService != null) ? resourceService.getResourceAsXML(resname) : null;
        if (resource == null) {
            MessageInf msg = new MessageInf(MessageInf.SGN_WARNING, AppLocal.getIntString("message.cannotprintticket"));
            msg.show(this);
        } else {
            try {
                ScriptEngine script = ScriptFactory.getScriptEngine(ScriptFactory.VELOCITY);
                script.put("ticket", ticket);
                script.put("customer", customer);
                ttp.printTicket(script.eval(resource).toString());
            } catch (ScriptException | TicketPrinterException e) {
                MessageInf msg = new MessageInf(MessageInf.SGN_WARNING,
                        AppLocal.getIntString("message.cannotprintticket"), e);
                msg.show(this);
            }
        }
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    // <editor-fold defaultstate="collapsed" desc="Generated
    private void initComponents() {
        jPanel2 = new JPanel();
        jPanel6 = new JPanel();
        btnCustomer = new JButton();
        btnSave = new JButton();
        jSeparator1 = new JSeparator();
        btnPay = new JButton();
        btnPrePay = new JButton();
        jPanel1 = new JPanel();
        jLabel3 = new JLabel();
        jLabel12 = new JLabel();
        jLabel5 = new JLabel();
        txtCard = new JTextField();
        jLabel1 = new JLabel();
        jLabel2 = new JLabel();
        txtCurdebt = new JTextField();
        txtCurdate = new JTextField();
        jLabel6 = new JLabel();
        txtName = new JTextField();
        txtMaxdebt = new JTextField();
        txtPrePay = new JEditorCurrency();
        txtTaxId = new JTextField();
        jLabel7 = new JLabel();
        lblPrePay = new JLabel();
        txtNotes = new JEditorString();
        jPanel4 = new JPanel();
        m_jKeys = new JEditorKeys();
        editorcard = new JEditorString();
        jButton1 = new JButton();

        setName("kriolos:customers:payment-panel");
        setMaximumSize(new Dimension(750, 450));
        setMinimumSize(new Dimension(650, 400));
        setPreferredSize(new Dimension(750, 450));
        setLayout(new BorderLayout());

        jPanel2.setMaximumSize(new Dimension(500, 55));
        jPanel2.setMinimumSize(new Dimension(500, 55));
        jPanel2.setPreferredSize(new Dimension(500, 55));
        jPanel2.setLayout(new BorderLayout());

        jPanel6.setMaximumSize(new Dimension(500, 55));
        jPanel6.setMinimumSize(new Dimension(500, 55));
        jPanel6.setPreferredSize(new Dimension(500, 55));

        btnCustomer.setName("kriolos:customers:payment-find-button");
        btnCustomer.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/customer_sml.png")));
        btnCustomer.setToolTipText(AppLocal.getIntString("tooltip.customerpay.customer"));
        btnCustomer.setFocusPainted(false);
        btnCustomer.setFocusable(false);
        btnCustomer.setMargin(new Insets(8, 14, 8, 14));
        btnCustomer.setPreferredSize(new Dimension(110, 45));
        btnCustomer.setRequestFocusEnabled(false);
        btnCustomer.addActionListener(this::btnCustomerActionPerformed);
        jPanel6.add(btnCustomer);

        btnSave.setName("kriolos:customers:payment-save-button");
        btnSave.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/filesave.png")));
        btnSave.setToolTipText(AppLocal.getIntString("tootltip.save"));
        btnSave.setFocusPainted(false);
        btnSave.setFocusable(false);
        btnSave.setMargin(new Insets(8, 14, 8, 14));
        btnSave.setPreferredSize(new Dimension(110, 45));
        btnSave.setRequestFocusEnabled(false);
        btnSave.addActionListener(this::btnSaveActionPerformed);
        jPanel6.add(btnSave);
        jPanel6.add(jSeparator1);

        btnPay.setName("kriolos:customers:payment-pay-button");
        btnPay.setFont(new Font("Arial", Font.PLAIN, 12));
        btnPay.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/pay.png")));
        btnPay.setText(AppLocal.getIntString("button.pay"));
        btnPay.setToolTipText(AppLocal.getIntString("tooltip.customerpay.pay"));
        btnPay.setFocusPainted(false);
        btnPay.setFocusable(false);
        btnPay.setMargin(new Insets(8, 14, 8, 14));
        btnPay.setMaximumSize(new Dimension(110, 44));
        btnPay.setMinimumSize(new Dimension(110, 44));
        btnPay.setPreferredSize(new Dimension(110, 45));
        btnPay.setRequestFocusEnabled(false);
        btnPay.addActionListener(this::btnPayActionPerformed);
        jPanel6.add(btnPay);

        btnPrePay.setName("kriolos:customers:payment-prepay-button");
        btnPrePay.setFont(new Font("Arial", Font.PLAIN, 12));
        btnPrePay.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/customer_add_sml.png")));
        btnPrePay.setText(AppLocal.getIntString("button.prepay"));
        btnPrePay.setToolTipText(AppLocal.getIntString("tooltip.prepay"));
        btnPrePay.setFocusPainted(false);
        btnPrePay.setFocusable(false);
        btnPrePay.setMargin(new Insets(8, 14, 8, 14));
        btnPrePay.setMaximumSize(new Dimension(110, 44));
        btnPrePay.setMinimumSize(new Dimension(110, 44));
        btnPrePay.setPreferredSize(new Dimension(110, 45));
        btnPrePay.setRequestFocusEnabled(false);
        btnPrePay.addActionListener(this::btnPrePayActionPerformed);
        jPanel6.add(btnPrePay);

        jPanel2.add(jPanel6, BorderLayout.LINE_START);

        add(jPanel2, BorderLayout.NORTH);

        jPanel1.setMaximumSize(new Dimension(400, 350));
        jPanel1.setMinimumSize(new Dimension(400, 350));
        jPanel1.setPreferredSize(new Dimension(400, 350));

        jLabel3.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel3.setText(AppLocal.getIntString("label.name"));
        jLabel3.setPreferredSize(new Dimension(150, 30));

        jLabel12.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel12.setText(AppLocal.getIntString("label.notes"));
        jLabel12.setPreferredSize(new Dimension(150, 30));

        jLabel5.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel5.setText(AppLocal.getIntString("label.card"));
        jLabel5.setPreferredSize(new Dimension(150, 30));

        txtCard.setName("kriolos:customers:payment-card");
        txtCard.setEditable(false);
        txtCard.setFont(new Font("Arial", Font.PLAIN, 14));
        txtCard.setFocusable(false);
        txtCard.setMinimumSize(new Dimension(64, 30));
        txtCard.setPreferredSize(new Dimension(0, 30));
        txtCard.setRequestFocusEnabled(false);

        jLabel1.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel1.setHorizontalAlignment(SwingConstants.CENTER);
        jLabel1.setText(AppLocal.getIntString("label.maxdebt"));
        jLabel1.setPreferredSize(new Dimension(120, 30));

        jLabel2.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel2.setHorizontalAlignment(SwingConstants.CENTER);
        jLabel2.setText(AppLocal.getIntString("label.curdebt"));
        jLabel2.setPreferredSize(new Dimension(120, 30));

        txtCurdebt.setName("kriolos:customers:payment-current-debt");
        txtCurdebt.setEditable(false);
        txtCurdebt.setFont(new Font("Arial", Font.PLAIN, 14));
        txtCurdebt.setHorizontalAlignment(JTextField.RIGHT);
        txtCurdebt.setFocusable(false);
        txtCurdebt.setPreferredSize(new Dimension(120, 30));
        txtCurdebt.setRequestFocusEnabled(false);

        txtCurdate.setName("kriolos:customers:payment-current-date");
        txtCurdate.setEditable(false);
        txtCurdate.setFont(new Font("Arial", Font.PLAIN, 14));
        txtCurdate.setHorizontalAlignment(JTextField.CENTER);
        txtCurdate.setFocusable(false);
        txtCurdate.setPreferredSize(new Dimension(120, 30));
        txtCurdate.setRequestFocusEnabled(false);

        jLabel6.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel6.setHorizontalAlignment(SwingConstants.CENTER);
        jLabel6.setText(AppLocal.getIntString("label.curdate"));
        jLabel6.setPreferredSize(new Dimension(120, 30));

        txtName.setName("kriolos:customers:payment-name");
        txtName.setEditable(false);
        txtName.setFont(new Font("Arial", Font.PLAIN, 14));
        txtName.setFocusable(false);
        txtName.setMinimumSize(new Dimension(64, 30));
        txtName.setPreferredSize(new Dimension(0, 30));
        txtName.setRequestFocusEnabled(false);

        txtMaxdebt.setName("kriolos:customers:payment-max-debt");
        txtMaxdebt.setEditable(false);
        txtMaxdebt.setFont(new Font("Arial", Font.PLAIN, 14));
        txtMaxdebt.setHorizontalAlignment(JTextField.RIGHT);
        txtMaxdebt.setFocusable(false);
        txtMaxdebt.setPreferredSize(new Dimension(120, 30));
        txtMaxdebt.setRequestFocusEnabled(false);

        txtPrePay.setName("kriolos:customers:payment-prepay-amount");
        txtPrePay.setForeground(new Color(0, 204, 255));
        txtPrePay.setToolTipText(AppLocal.getIntString("tooltip.customerpay.prepay"));
        txtPrePay.setEnabled(false);
        txtPrePay.setFont(new Font("Arial", Font.BOLD, 14));
        txtPrePay.setPreferredSize(new Dimension(200, 30));

        txtTaxId.setName("kriolos:customers:payment-tax-id");
        txtTaxId.setEditable(false);
        txtTaxId.setFont(new Font("Arial", Font.PLAIN, 14));
        txtTaxId.setFocusable(false);
        txtTaxId.setMinimumSize(new Dimension(64, 30));
        txtTaxId.setPreferredSize(new Dimension(150, 30));
        txtTaxId.setRequestFocusEnabled(false);

        jLabel7.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel7.setText(AppLocal.getIntString("label.taxid"));
        jLabel7.setPreferredSize(new Dimension(150, 30));

        lblPrePay.setFont(new Font("Arial", Font.PLAIN, 14));
        lblPrePay.setText(AppLocal.getIntString("label.prepay"));
        lblPrePay.setPreferredSize(new Dimension(120, 30));

        txtNotes.setName("kriolos:customers:payment-notes");
        txtNotes.setToolTipText(AppLocal.getIntString("tooltip.customerpay.notes"));
        txtNotes.setEnabled(false);
        txtNotes.setFont(new Font("Arial", Font.PLAIN, 14));
        txtNotes.setPreferredSize(new Dimension(250, 100));

        GroupLayout jPanel1Layout = new GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
                jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(jPanel1Layout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                        .addGroup(jPanel1Layout.createSequentialGroup()
                                                .addComponent(jLabel3, GroupLayout.PREFERRED_SIZE, 140, GroupLayout.PREFERRED_SIZE)
                                                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                                .addComponent(txtName, GroupLayout.PREFERRED_SIZE, 240, GroupLayout.PREFERRED_SIZE))
                                        .addGroup(jPanel1Layout.createSequentialGroup()
                                                .addComponent(jLabel5, GroupLayout.PREFERRED_SIZE, 140, GroupLayout.PREFERRED_SIZE)
                                                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                                .addComponent(txtCard, GroupLayout.PREFERRED_SIZE, 240, GroupLayout.PREFERRED_SIZE))
                                        .addGroup(jPanel1Layout.createSequentialGroup()
                                                .addComponent(jLabel7, GroupLayout.PREFERRED_SIZE, 140, GroupLayout.PREFERRED_SIZE)
                                                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                                .addComponent(txtTaxId, GroupLayout.PREFERRED_SIZE, 240, GroupLayout.PREFERRED_SIZE))
                                        .addGroup(jPanel1Layout.createSequentialGroup()
                                                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                                        .addComponent(jLabel12, GroupLayout.PREFERRED_SIZE, 140, GroupLayout.PREFERRED_SIZE)
                                                        .addComponent(lblPrePay, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING, false)
                                                        .addComponent(txtNotes, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                                        .addComponent(txtPrePay, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                                        .addGroup(jPanel1Layout.createSequentialGroup()
                                                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                                        .addGroup(jPanel1Layout.createSequentialGroup()
                                                                .addComponent(txtMaxdebt, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                                                .addComponent(txtCurdebt, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                                        .addGroup(jPanel1Layout.createSequentialGroup()
                                                                .addComponent(jLabel1, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                                                .addComponent(jLabel2, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)))
                                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                                        .addComponent(jLabel6, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                        .addComponent(txtCurdate, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))))
                                .addContainerGap()));
        jPanel1Layout.setVerticalGroup(
                jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(jPanel1Layout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                        .addComponent(jLabel7, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(txtTaxId, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                        .addComponent(jLabel3, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(txtName, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                        .addComponent(jLabel5, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(txtCard, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                        .addComponent(jLabel12, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(txtNotes, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.TRAILING)
                                        .addComponent(lblPrePay, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(txtPrePay, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                .addGap(30, 30, 30)
                                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                        .addComponent(jLabel1, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(jLabel2, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(jLabel6, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                        .addComponent(txtCurdebt, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(txtMaxdebt, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(txtCurdate, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                .addContainerGap(40, Short.MAX_VALUE)));

        add(jPanel1, BorderLayout.CENTER);

        jPanel4.setMaximumSize(new Dimension(300, 400));
        jPanel4.setMinimumSize(new Dimension(300, 400));
        jPanel4.setPreferredSize(new Dimension(300, 400));
        jPanel4.setLayout(new BoxLayout(jPanel4, BoxLayout.Y_AXIS));

        m_jKeys.setName("kriolos:customers:payment-keys");
        m_jKeys.setMaximumSize(new Dimension(300, 300));
        m_jKeys.setMinimumSize(new Dimension(300, 300));
        m_jKeys.addActionListener(this::m_jKeysActionPerformed);
        jPanel4.add(m_jKeys);

        editorcard.setName("kriolos:customers:payment-card-editor");
        editorcard.setFont(new Font("Arial", Font.PLAIN, 14));
        editorcard.setMaximumSize(new Dimension(2147483647, 30));
        editorcard.setMinimumSize(new Dimension(100, 30));
        editorcard.setPreferredSize(new Dimension(100, 30));
        jPanel4.add(editorcard);

        jButton1.setName("kriolos:customers:payment-read-button");
        jButton1.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/ok.png")));
        jButton1.setFocusPainted(false);
        jButton1.setFocusable(false);
        jButton1.setHorizontalTextPosition(SwingConstants.RIGHT);
        jButton1.setMargin(new Insets(14, 14, 8, 14));
        jButton1.setMaximumSize(new Dimension(104, 44));
        jButton1.setMinimumSize(new Dimension(104, 44));
        jButton1.setPreferredSize(new Dimension(110, 45));
        jButton1.setRequestFocusEnabled(false);
        jButton1.addActionListener(this::jButton1ActionPerformed);
        jPanel4.add(jButton1);

        add(jPanel4, BorderLayout.EAST);
    }

    private void jButton1ActionPerformed(java.awt.event.ActionEvent evt) {// GEN-FIRST:event_jButton1ActionPerformed

        readCustomer();

    }// GEN-LAST:event_jButton1ActionPerformed

    private void m_jKeysActionPerformed(java.awt.event.ActionEvent evt) {// GEN-FIRST:event_m_jKeysActionPerformed

        readCustomer();

    }// GEN-LAST:event_m_jKeysActionPerformed

    private void btnCustomerActionPerformed(java.awt.event.ActionEvent evt) {// GEN-FIRST:event_btnCustomerActionPerformed

        CustomerInfo customer = JCustomerFinderPanel.show(this, customerService);
        if (customer != null) {
            try {
                CustomerInfoExt c = customerService.findCustomerInfoExtById(customer.getId());
                if (c == null) {
                    MessageInf msg = new MessageInf(MessageInf.SGN_WARNING,
                            AppLocal.getIntString("message.cannotfindcustomer"));
                    msg.show(this);
                } else {
                    editCustomer(c);
                }
            } catch (BasicException ex) {
                MessageInf msg = new MessageInf(MessageInf.SGN_WARNING,
                        AppLocal.getIntString("message.cannotfindcustomer"), ex);
                msg.show(this);
            }
        }
        editorcard.reset();
        editorcard.activate();

    }// GEN-LAST:event_btnCustomerActionPerformed

    private void btnPayActionPerformed(java.awt.event.ActionEvent evt) {// GEN-FIRST:event_btnPayActionPerformed

        paymentdialog.setPrintSelected(true);

        // Check if Pay is enabled
        if (enablePay() && paymentdialog.showDialog(customerext.getAccdebt(), null)) {

            // Save the ticket
            TicketInfo ticket = new TicketInfo();
            ticket.setTicketType(TicketInfo.RECEIPT_PAYMENT);

            List<PaymentInfo> payments = paymentdialog.getSelectedPayments();

            double total = 0.0;
            for (PaymentInfo p : payments) {
                total += p.getTotal();
            }

            payments.add(new PaymentInfoTicket(-total, "debtpaid"));

            ticket.setPayments(payments);

            ticket.setUser(app.getAppUserView().getUser().getUserInfo());
            ticket.setActiveCash(app.getActiveCashIndex());
            ticket.setDate(new Date());
            ticket.setCustomer(customerext);

            try {
                ticketLifecycleService.saveTicket(SaveTicketCommand.of(ticket, app.getInventoryLocation()));
            } catch (BasicException eData) {
                MessageInf msg = new MessageInf(MessageInf.SGN_NOTICE, AppLocal.getIntString("message.nosaveticket"),
                        eData);
                msg.show(this);
            }

            // reload customer
            CustomerInfoExt c;
            try {
                c = customerService.findCustomerInfoExtById(customerext.getId());
                if (c == null) {
                    MessageInf msg = new MessageInf(MessageInf.SGN_WARNING,
                            AppLocal.getIntString("message.cannotfindcustomer"));
                    msg.show(this);
                } else {
                    editCustomer(c);
                }
            } catch (BasicException ex) {
                c = null;
                MessageInf msg = new MessageInf(MessageInf.SGN_WARNING,
                        AppLocal.getIntString("message.cannotfindcustomer"), ex);
                msg.show(this);
            }

            String ptinerSelected = paymentdialog.isPrintSelected() ? "Printer.CustomerPaid" : "Printer.CustomerPaid2";
            printTicket(ptinerSelected, ticket, c);
        }

        editorcard.reset();
        editorcard.activate();

    }// GEN-LAST:event_btnPayActionPerformed

    private void btnSaveActionPerformed(java.awt.event.ActionEvent evt) {// GEN-FIRST:event_btnSaveActionPerformed

        if (dirty.isDirty()) {
            save();

            editorcard.reset();
            editorcard.activate();
        }

    }// GEN-LAST:event_btnSaveActionPerformed

    private void btnPrePayActionPerformed(java.awt.event.ActionEvent evt) {// GEN-FIRST:event_btnPrePayActionPerformed

        txtPrePay.setFocusable(true);
        txtPrePay.requestFocusInWindow();

        if (!StringUtils.isNumeric(txtPrePay.getText())) {
            double prepay = Double.parseDouble(txtPrePay.getText());
            Formats.CURRENCY.formatValue(RoundUtils.getValue(prepay));
            paymentdialog.setPrintSelected(true);

            if (paymentdialog.showDialog(prepay, null)) {

                TicketInfo ticket = new TicketInfo();
                ticket.setTicketType(TicketInfo.RECEIPT_PAYMENT);
                List<PaymentInfo> payments = paymentdialog.getSelectedPayments();

                double total = 0.0;
                for (PaymentInfo p : payments) {
                    total += p.getTotal();
                }

                total = Double.parseDouble(txtPrePay.getText());

                payments.add(new PaymentInfoTicket(-total, "debtpaid"));

                ticket.setPayments(payments);

                ticket.setUser(app.getAppUserView().getUser().getUserInfo());
                ticket.setActiveCash(app.getActiveCashIndex());
                ticket.setDate(new Date());
                ticket.setCustomer(customerext);

                try {
                    ticketLifecycleService.saveTicket(SaveTicketCommand.of(ticket, app.getInventoryLocation()));
                } catch (BasicException eData) {
                    MessageInf msg = new MessageInf(MessageInf.SGN_NOTICE,
                            AppLocal.getIntString("message.nosaveticket"), eData);
                    msg.show(this);
                }

                CustomerInfoExt c = null;
                ;
                try {
                    c = customerService.findCustomerInfoExtById(customerext.getId());
                    if (c == null) {
                        MessageInf msg = new MessageInf(MessageInf.SGN_WARNING,
                                AppLocal.getIntString("message.cannotfindcustomer"));
                        msg.show(this);
                    } else {
                        editCustomer(c);
                    }
                } catch (BasicException ex) {
                    MessageInf msg = new MessageInf(MessageInf.SGN_WARNING,
                            AppLocal.getIntString("message.cannotfindcustomer"), ex);
                    msg.show(this);
                }

                printTicket(paymentdialog.isPrintSelected()
                        ? "Printer.CustomerPaid"
                        : "Printer.CustomerPaid2",
                        ticket, c);
            }

            editorcard.reset();
            editorcard.activate();
        } else {
            MessageInf msg = new MessageInf(MessageInf.SGN_WARNING,
                    AppLocal.getIntString("customerspayment.prepay.empty"));
        }
    }// GEN-LAST:event_btnPrePayActionPerformed

    JButton getFindCustomerButton() {
        return btnCustomer;
    }

    JButton getPayButton() {
        return btnPay;
    }

    JButton getPrePayButton() {
        return btnPrePay;
    }

    JTextField getCustomerNameField() {
        return txtName;
    }

    JEditorKeys getEditorKeys() {
        return m_jKeys;
    }

    private JButton btnCustomer;
    private JButton btnPay;
    private JButton btnPrePay;
    private JButton btnSave;
    private JEditorString editorcard;
    private JButton jButton1;
    private JLabel jLabel1;
    private JLabel jLabel12;
    private JLabel jLabel2;
    private JLabel jLabel3;
    private JLabel jLabel5;
    private JLabel jLabel6;
    private JLabel jLabel7;
    private JPanel jPanel1;
    private JPanel jPanel2;
    private JPanel jPanel4;
    private JPanel jPanel6;
    private JSeparator jSeparator1;
    private JLabel lblPrePay;
    private JEditorKeys m_jKeys;
    private JTextField txtCard;
    private JTextField txtCurdate;
    private JTextField txtCurdebt;
    private JTextField txtMaxdebt;
    private JTextField txtName;
    private JEditorString txtNotes;
    private JEditorCurrency txtPrePay;
    private JTextField txtTaxId;
}
