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

package com.openbravo.pos.voucher;

import com.openbravo.basic.AppLocal;
import com.openbravo.basic.BasicException;
import com.openbravo.data.user.DirtyManager;
import com.openbravo.data.user.EditorRecord;
import com.openbravo.format.Formats;
import com.openbravo.pos.admin.DataLogicSystem;
import com.openbravo.pos.customers.CustomerInfo;
import com.openbravo.pos.customers.CustomerService;
import com.openbravo.pos.customers.DataLogicCustomers;
import com.openbravo.pos.customers.JCustomerFinderPanel;
import com.openbravo.pos.panels.AppView;
import com.openbravo.pos.resources.ResourceService;
import com.openbravo.pos.util.FormatsDoubleConverter;
import com.openbravo.ui.data.binding.SwingBinder;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.awt.image.BufferedImage;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.GroupLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTextField;
import javax.swing.LayoutStyle;
import javax.swing.SwingConstants;

/**
 * Modernized editor for Vouchers with SwingBinder two-way binding,
 * real-time validation, and headless testability.
 *
 * @author KiolOS
 * @author KriolOS
 */
public final class VoucherEditor extends javax.swing.JPanel implements EditorRecord<Object> {

    private static final Logger LOGGER = Logger.getLogger(VoucherEditor.class.getName());
    private static final long serialVersionUID = 1L;

    /**
     * Presentation model for two-way Swing data binding.
     */
    public static class VoucherModel {
        private String id;
        private String voucherNumber;
        private String customerId;
        private String customerName;
        private Double amount;
        private String status;

        public VoucherModel() {
        }

        public VoucherModel(String id, String voucherNumber, String customerId, String customerName, Double amount, String status) {
            this.id = id;
            this.voucherNumber = voucherNumber;
            this.customerId = customerId;
            this.customerName = customerName;
            this.amount = amount;
            this.status = status;
        }

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getVoucherNumber() {
            return voucherNumber;
        }

        public void setVoucherNumber(String voucherNumber) {
            this.voucherNumber = voucherNumber;
        }

        public String getCustomerId() {
            return customerId;
        }

        public void setCustomerId(String customerId) {
            this.customerId = customerId;
        }

        public String getCustomerName() {
            return customerName;
        }

        public void setCustomerName(String customerName) {
            this.customerName = customerName;
        }

        public Double getAmount() {
            return amount;
        }

        public void setAmount(Double amount) {
            this.amount = amount;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }
    }

    private String voucherId;
    private final CustomerService customerService;
    @Deprecated
    private final DataLogicCustomers dlCustomers;
    private final ResourceService resourceService;
    @Deprecated
    private final DataLogicSystem dlSystem;
    private final VoucherService voucherService;
    private CustomerInfo customerInfo;
    private final AppView m_app;
    private DirtyManager dirty;
    private SwingBinder<VoucherModel> binder;

    /**
     * Headless constructor for testing without active GUI/database session.
     *
     * @param dirty dirty state manager
     */
    public VoucherEditor(DirtyManager dirty) {
        this(dirty, null, null, null, null);
    }

    public VoucherEditor(DirtyManager dirty, AppView app) {
        this(dirty, app, null, null, null);
    }

    public VoucherEditor(DirtyManager dirty, AppView app, VoucherService voucherService) {
        this(dirty, app, voucherService, null, null);
    }

    public VoucherEditor(DirtyManager dirty, AppView app, VoucherService voucherService, CustomerService customerService) {
        this(dirty, app, voucherService, customerService, null);
    }

    public VoucherEditor(DirtyManager dirty, AppView app, VoucherService voucherService, CustomerService customerService, ResourceService resourceService) {
        this.m_app = app;
        this.dirty = dirty;

        initComponents();

        this.customerService = customerService != null ? customerService : (app != null ? app.getBean(CustomerService.class) : null);
        this.dlCustomers = (this.customerService instanceof DataLogicCustomers) ? (DataLogicCustomers) this.customerService : (app != null ? app.getBean(DataLogicCustomers.class) : null);
        this.resourceService = resourceService != null ? resourceService : (app != null ? app.getBean(ResourceService.class) : null);
        this.dlSystem = (this.resourceService instanceof DataLogicSystem) ? (DataLogicSystem) this.resourceService : null;
        this.voucherService = voucherService != null ? voucherService : (app != null ? app.getBean(VoucherService.class) : null);

        if (dirty != null) {
            voucherNumberTField.getDocument().addDocumentListener(dirty);
            voucherCustomerTField.getDocument().addDocumentListener(dirty);
            voucherAmountTField.getDocument().addDocumentListener(dirty);
            voucherStatusTField.getDocument().addDocumentListener(dirty);
        }

        printBtn.setVisible(true);
        jLblStatus.setIcon(null);
        statusIcon.setIcon(null);

        initValidator();
        writeValueEOF();
    }

    private void initValidator() {
        binder = new SwingBinder<>(new VoucherModel());

        // Mandatory Voucher Number
        binder.forField(voucherNumberTField)
                .asRequired(AppLocal.getIntString("validation.required", AppLocal.getIntString("label.Number")))
                .bind(VoucherModel::getVoucherNumber, VoucherModel::setVoucherNumber);

        // Mandatory Customer Name
        binder.forField(voucherCustomerTField)
                .asRequired(AppLocal.getIntString("validation.required", AppLocal.getIntString("label.customer")))
                .bind(VoucherModel::getCustomerName, VoucherModel::setCustomerName);

        // Mandatory Positive Amount
        binder.forField(voucherAmountTField)
                .withConverter(new FormatsDoubleConverter())
                .withValidator(v -> v != null && v > 0.0, AppLocal.getIntString("validation.number.positive", AppLocal.getIntString("label.paymenttotal")))
                .bind(VoucherModel::getAmount, VoucherModel::setAmount);

        // Mandatory Status
        binder.forField(voucherStatusTField)
                .asRequired(AppLocal.getIntString("validation.required", AppLocal.getIntString("label.Status")))
                .bind(VoucherModel::getStatus, VoucherModel::setStatus);

        binder.addStatusChangeListener(() -> {
            if (dirty != null) {
                dirty.setDirty(true);
            }
        });
    }

    public boolean isFormValid() {
        return binder == null || binder.validate();
    }

    VoucherModel toModel() {
        Double amt = null;
        try {
            amt = Formats.DOUBLE.parseValue(voucherAmountTField.getText());
        } catch (BasicException e) {
            Logger.getLogger(VoucherEditor.class.getName()).log(Level.FINE, "Ignored exception", e);
            // keep null
        }
        return new VoucherModel(
                voucherId,
                voucherNumberTField.getText(),
                customerInfo != null ? customerInfo.getId() : null,
                voucherCustomerTField.getText(),
                amt,
                voucherStatusTField.getText()
        );
    }

    private void updateStatusIcon(String status) {
        if (status == null) {
            jLblStatus.setIcon(null);
            statusIcon.setIcon(null);
            return;
        }
        switch (status) {
            case VoucherInfo.VOUCHER_STATUS_AVAILABLE -> {
                var url = getClass().getResource("/com/openbravo/images/ok.png");
                if (url != null) {
                    statusIcon.setIcon(new ImageIcon(url));
                }
                statusIcon.setToolTipText("Available");
            }
            case VoucherInfo.VOUCHER_STATUS_REDEEMED -> {
                var url = getClass().getResource("/com/openbravo/images/refundit.png");
                if (url != null) {
                    statusIcon.setIcon(new ImageIcon(url));
                }
                statusIcon.setToolTipText("Redeemed");
            }
            default -> {
                jLblStatus.setIcon(null);
                statusIcon.setIcon(null);
            }
        }
    }

    @Deprecated
    public DataLogicVouchers getDataLogicVouchers() {
        return voucherService instanceof DataLogicVouchers dl ? dl : null;
    }

    @Override
    public void writeValueEOF() {
        voucherId = null;
        customerInfo = null;
        if (binder != null) {
            binder.clear();
        } else {
            voucherNumberTField.setText(null);
            voucherCustomerTField.setText(null);
            voucherAmountTField.setText(null);
            voucherStatusTField.setText(null);
        }
        voucherNumberTField.setEnabled(false);
        voucherCustomerTField.setEnabled(false);
        voucherAmountTField.setEnabled(false);
        voucherStatusTField.setEnabled(false);
        customerSelectorBtn.setEnabled(false);
        printBtn.setEnabled(false);
        jLblStatus.setIcon(null);
        statusIcon.setIcon(null);
    }

    @Override
    public void writeValueInsert() {
        voucherId = UUID.randomUUID().toString();
        customerInfo = null;
        voucherNumberTField.setText(generateVoucherNumber());
        voucherNumberTField.setEnabled(true);
        voucherCustomerTField.setText(null);
        voucherCustomerTField.setEnabled(true);
        voucherAmountTField.setText(null);
        voucherAmountTField.setEnabled(true);
        voucherStatusTField.setText(VoucherInfo.VOUCHER_STATUS_AVAILABLE);
        voucherStatusTField.setEnabled(false);
        customerSelectorBtn.setEnabled(true);
        printBtn.setEnabled(true);
        updateStatusIcon(VoucherInfo.VOUCHER_STATUS_AVAILABLE);

        if (binder != null) {
            binder.readBean(toModel());
        }
    }

    @Override
    public void writeValueDelete(Object value) {
        if (value == null) {
            writeValueEOF();
            return;
        }

        String status = null;
        if (value instanceof Object[] attr) {
            voucherId = (String) attr[0];
            voucherNumberTField.setText(Formats.STRING.formatValue((String) attr[1]));
            String custId = attr[2] != null ? attr[2].toString() : null;
            if (customerService != null && custId != null) {
                try {
                    customerInfo = customerService.getCustomerInfo(custId);
                } catch (BasicException ex) {
                    LOGGER.log(Level.WARNING, "Exception fetching customer info", ex);
                }
            }
            voucherCustomerTField.setText(customerInfo != null ? customerInfo.getName() : (custId != null ? custId : ""));
            voucherAmountTField.setText(Formats.DOUBLE.formatValue((Double) attr[3]));
            status = Formats.STRING.formatValue((String) attr[4]);
            voucherStatusTField.setText(status);
        } else if (value instanceof VoucherInfo vi) {
            voucherId = vi.getId();
            voucherNumberTField.setText(Formats.STRING.formatValue(vi.getVoucherNumber()));
            voucherCustomerTField.setText(Formats.STRING.formatValue(vi.getCustomerName()));
            voucherAmountTField.setText(Formats.DOUBLE.formatValue(vi.getAmount()));
            status = Formats.STRING.formatValue(vi.getStatus());
            voucherStatusTField.setText(status);
        } else if (value instanceof VoucherModel vm) {
            voucherId = vm.getId();
            voucherNumberTField.setText(Formats.STRING.formatValue(vm.getVoucherNumber()));
            voucherCustomerTField.setText(Formats.STRING.formatValue(vm.getCustomerName()));
            voucherAmountTField.setText(Formats.DOUBLE.formatValue(vm.getAmount()));
            status = Formats.STRING.formatValue(vm.getStatus());
            voucherStatusTField.setText(status);
        }

        if (VoucherInfo.VOUCHER_STATUS_AVAILABLE.equals(status)) {
            voucherNumberTField.setEnabled(false);
            voucherCustomerTField.setEnabled(false);
            voucherAmountTField.setEnabled(false);
            voucherStatusTField.setEnabled(false);
            customerSelectorBtn.setEnabled(false);
            printBtn.setEnabled(false);
            updateStatusIcon(status);
        } else {
            JOptionPane.showMessageDialog(this,
                    AppLocal.getIntString("message.voucherdelete"),
                    AppLocal.getIntString("Check"),
                    JOptionPane.WARNING_MESSAGE);
        }

        if (binder != null) {
            binder.readBean(toModel());
        }
    }

    @Override
    public void writeValueEdit(Object value) {
        if (value == null) {
            writeValueEOF();
            return;
        }

        String status = null;
        if (value instanceof Object[] attr) {
            voucherId = (String) attr[0];
            voucherNumberTField.setText(Formats.STRING.formatValue((String) attr[1]));
            String custId = attr[2] != null ? attr[2].toString() : null;
            if (customerService != null && custId != null) {
                try {
                    customerInfo = customerService.getCustomerInfo(custId);
                } catch (BasicException ex) {
                    LOGGER.log(Level.WARNING, "Exception fetching customer info", ex);
                }
            }
            voucherCustomerTField.setText(customerInfo != null ? customerInfo.getName() : (custId != null ? custId : ""));
            voucherAmountTField.setText(Formats.DOUBLE.formatValue((Double) attr[3]));
            status = Formats.STRING.formatValue((String) attr[4]);
            voucherStatusTField.setText(status);
        } else if (value instanceof VoucherInfo vi) {
            voucherId = vi.getId();
            voucherNumberTField.setText(Formats.STRING.formatValue(vi.getVoucherNumber()));
            voucherCustomerTField.setText(Formats.STRING.formatValue(vi.getCustomerName()));
            voucherAmountTField.setText(Formats.DOUBLE.formatValue(vi.getAmount()));
            status = Formats.STRING.formatValue(vi.getStatus());
            voucherStatusTField.setText(status);
        } else if (value instanceof VoucherModel vm) {
            voucherId = vm.getId();
            voucherNumberTField.setText(Formats.STRING.formatValue(vm.getVoucherNumber()));
            voucherCustomerTField.setText(Formats.STRING.formatValue(vm.getCustomerName()));
            voucherAmountTField.setText(Formats.DOUBLE.formatValue(vm.getAmount()));
            status = Formats.STRING.formatValue(vm.getStatus());
            voucherStatusTField.setText(status);
        }

        printBtn.setEnabled(true);

        if (VoucherInfo.VOUCHER_STATUS_REDEEMED.equals(status)) {
            voucherNumberTField.setEnabled(false);
            voucherCustomerTField.setEnabled(false);
            voucherAmountTField.setEnabled(false);
            voucherStatusTField.setEnabled(false);
            customerSelectorBtn.setEnabled(false);
        } else {
            voucherNumberTField.setEnabled(true);
            voucherCustomerTField.setEnabled(true);
            voucherAmountTField.setEnabled(true);
            voucherStatusTField.setEnabled(false);
            customerSelectorBtn.setEnabled(true);
        }

        updateStatusIcon(status);

        if (binder != null) {
            binder.readBean(toModel());
        }
    }

    @Override
    public Object createValue() throws BasicException {
        if (binder != null) {
            try {
                binder.writeBean(toModel());
            } catch (SwingBinder.ValidationException ex) {
                Logger.getLogger(VoucherEditor.class.getName()).log(Level.FINE, "Ignored exception", ex);
                // validation status surfaced via isFormValid()
            }
        }

        Double amount = null;
        try {
            amount = Formats.DOUBLE.parseValue(voucherAmountTField.getText());
        } catch (BasicException ex) {
            Logger.getLogger(VoucherEditor.class.getName()).log(Level.FINE, "Ignored exception", ex);
            // fallback
        }

        Object[] attr = new Object[5];
        attr[0] = voucherId;
        attr[1] = voucherNumberTField.getText();
        attr[2] = customerInfo != null ? customerInfo.getId() : null;
        attr[3] = amount;
        attr[4] = voucherStatusTField.getText();

        return attr;
    }

    @Override
    public Component getComponent() {
        return this;
    }

    @Override
    public void refresh() {
    }

    public JTextField getVoucherNumberField() {
        return voucherNumberTField;
    }

    public JTextField getCustomerField() {
        return voucherCustomerTField;
    }

    public JTextField getAmountField() {
        return voucherAmountTField;
    }

    public JTextField getStatusField() {
        return voucherStatusTField;
    }

    JButton getPrintButton() {
        return printBtn;
    }

    JButton getCustomerSelectorButton() {
        return customerSelectorBtn;
    }

    JLabel getStatusIcon() {
        return statusIcon;
    }

    SwingBinder<VoucherModel> getBinder() {
        return binder;
    }

    void setCustomerInfo(CustomerInfo customerInfo) {
        this.customerInfo = customerInfo;
        if (customerInfo != null) {
            voucherCustomerTField.setText(customerInfo.getName());
        }
    }

    CustomerInfo getCustomerInfo() {
        return customerInfo;
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    private JButton customerSelectorBtn;
    private JLabel jLabel2;
    private JLabel jLabel3;
    private JLabel jLabel5;
    private JLabel jLblStatus;
    private JButton printBtn;
    private JLabel statusIcon;
    private JTextField voucherAmountTField;
    private JTextField voucherCustomerTField;
    private JTextField voucherNumberTField;
    private JTextField voucherStatusTField;

    private void initComponents() {
        jLabel2 = new JLabel();
        voucherNumberTField = new JTextField();
        jLabel3 = new JLabel();
        voucherCustomerTField = new JTextField();
        voucherAmountTField = new JTextField();
        jLabel5 = new JLabel();
        printBtn = new JButton();
        jLblStatus = new JLabel();
        voucherStatusTField = new JTextField();
        customerSelectorBtn = new JButton();
        statusIcon = new JLabel();

        setName("kriolos:voucher:voucher-editor");
        setFont(new Font("Arial", Font.PLAIN, 14));

        jLabel2.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel2.setText(AppLocal.getIntString("label.Number"));
        jLabel2.setPreferredSize(new Dimension(100, 30));

        voucherNumberTField.setName("kriolos:voucher:voucher-number");
        voucherNumberTField.setFont(new Font("Arial", Font.PLAIN, 14));
        voucherNumberTField.setPreferredSize(new Dimension(240, 30));

        jLabel3.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel3.setText(AppLocal.getIntString("label.customer"));
        jLabel3.setPreferredSize(new Dimension(100, 30));

        voucherCustomerTField.setName("kriolos:voucher:voucher-customer");
        voucherCustomerTField.setEditable(false);
        voucherCustomerTField.setFont(new Font("Arial", Font.PLAIN, 14));
        voucherCustomerTField.setPreferredSize(new Dimension(240, 30));

        voucherAmountTField.setName("kriolos:voucher:voucher-amount");
        voucherAmountTField.setFont(new Font("Arial", Font.PLAIN, 14));
        voucherAmountTField.setHorizontalAlignment(JTextField.TRAILING);
        voucherAmountTField.setPreferredSize(new Dimension(240, 30));

        jLabel5.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel5.setText(AppLocal.getIntString("label.paymenttotal"));
        jLabel5.setPreferredSize(new Dimension(100, 30));

        printBtn.setName("kriolos:voucher:voucher-print-button");
        printBtn.setFont(new Font("Arial", Font.PLAIN, 12));
        printBtn.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/printer24.png")));
        printBtn.setText(AppLocal.getIntString("button.print"));
        printBtn.setToolTipText(AppLocal.getIntString("button.print"));
        printBtn.setFocusPainted(false);
        printBtn.setFocusable(false);
        printBtn.setMargin(new Insets(8, 14, 8, 14));
        printBtn.setPreferredSize(new Dimension(80, 45));
        printBtn.setRequestFocusEnabled(false);
        printBtn.addActionListener(evt -> onPrintVoucher());

        jLblStatus.setFont(new Font("Arial", Font.PLAIN, 14));
        jLblStatus.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/ok.png")));
        jLblStatus.setText(AppLocal.getIntString("label.Status"));
        jLblStatus.setHorizontalTextPosition(SwingConstants.LEADING);
        jLblStatus.setPreferredSize(new Dimension(100, 30));

        voucherStatusTField.setName("kriolos:voucher:voucher-status");
        voucherStatusTField.setFont(new Font("Arial", Font.PLAIN, 14));
        voucherStatusTField.setPreferredSize(new Dimension(240, 30));

        customerSelectorBtn.setName("kriolos:voucher:voucher-customer-button");
        customerSelectorBtn.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/customer_sml.png")));
        customerSelectorBtn.setToolTipText("Open Customers");
        customerSelectorBtn.setFocusPainted(false);
        customerSelectorBtn.setFocusable(false);
        customerSelectorBtn.setMargin(new Insets(8, 14, 8, 14));
        customerSelectorBtn.setPreferredSize(new Dimension(100, 30));
        customerSelectorBtn.setRequestFocusEnabled(false);
        customerSelectorBtn.addActionListener(evt -> onSelectCustomer());

        statusIcon.setToolTipText("");

        GroupLayout layout = new GroupLayout(this);
        setLayout(layout);
        layout.setHorizontalGroup(
                layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                        .addGroup(layout.createSequentialGroup()
                                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                                        .addComponent(jLabel2, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                        .addComponent(jLabel3, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                                        .addComponent(voucherNumberTField, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                        .addGroup(layout.createSequentialGroup()
                                                                .addComponent(voucherCustomerTField, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                                .addGap(26, 26, 26)
                                                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING, false)
                                                                        .addComponent(statusIcon, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                                                        .addComponent(customerSelectorBtn, GroupLayout.DEFAULT_SIZE, 62, Short.MAX_VALUE)))))
                                        .addGroup(layout.createSequentialGroup()
                                                .addComponent(jLabel5, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                                .addComponent(voucherAmountTField, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                        .addGroup(layout.createSequentialGroup()
                                                .addComponent(jLblStatus, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                                        .addComponent(voucherStatusTField, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                        .addComponent(printBtn, GroupLayout.PREFERRED_SIZE, 95, GroupLayout.PREFERRED_SIZE))))
                                .addContainerGap(72, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
                layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                        .addComponent(jLabel2, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(voucherNumberTField, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                        .addGroup(layout.createSequentialGroup()
                                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                                        .addComponent(jLabel3, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                        .addComponent(voucherCustomerTField, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                                        .addComponent(jLabel5, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                        .addComponent(voucherAmountTField, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING, false)
                                                        .addComponent(jLblStatus, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                                        .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                                                .addComponent(voucherStatusTField, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                                                .addComponent(statusIcon, GroupLayout.PREFERRED_SIZE, 30, GroupLayout.PREFERRED_SIZE))))
                                        .addComponent(customerSelectorBtn, GroupLayout.PREFERRED_SIZE, 45, GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED, 7, Short.MAX_VALUE)
                                .addComponent(printBtn, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addGap(12, 12, 12))
        );
    }

    private void onPrintVoucher() {
        try {
            VoucherInfo voucherInfo = voucherService.getVoucherAll(voucherId);
            BufferedImage image = (resourceService != null) ? resourceService.getResourceAsImage("Window.Logo") : null;
            if (voucherInfo != null) {
                JVoucherReportPanel.show(this, m_app, voucherInfo, image);
            }
        } catch (BasicException ex) {
            LOGGER.log(Level.WARNING, "Exception Create voucher printer dialog", ex);
        }
    }

    private void onSelectCustomer() {
        if (customerService != null) {
            CustomerInfo selected = JCustomerFinderPanel.show(this, customerService);
            if (selected != null) {
                customerInfo = selected;
                voucherCustomerTField.setText(customerInfo.getName());
                if (binder != null) {
                    binder.readBean(toModel());
                }
            }
        }
    }

    public boolean isDataValid() {
        return isFormValid();
    }

    /** 
     * Voucher Number generator
     * 
     * @return voucher number ("VO-{MM-yy}-{SEQ}" e.g. "VO-10-26-00001")
     */
    public String generateVoucherNumber() {
        if (voucherService == null) {
            return "VO-AUTO-00001";
        }
        try {
            return voucherService.generateNextVoucherNumber();
        } catch (BasicException ex) {
            LOGGER.log(Level.WARNING, "Exception generate voucher number", ex);
            return "VO-AUTO-00001";
        }
    }

}
