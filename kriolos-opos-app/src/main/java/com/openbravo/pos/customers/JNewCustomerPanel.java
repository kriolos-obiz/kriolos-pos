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

import com.openbravo.basic.AppLocal;
import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.MessageInf;
import com.openbravo.data.gui.modal.PosUIModal;
import com.openbravo.data.user.DirtyManager;
import com.openbravo.pos.container.BeanFactoryException;
import com.openbravo.pos.panels.AppView;

import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.io.Serial;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Programmatic Swing dialog panel for quick creation of a new customer record.
 */
public class JNewCustomerPanel extends JPanel {

    private static final Logger LOGGER = Logger.getLogger(JNewCustomerPanel.class.getName());

    @Serial
    private static final long serialVersionUID = 1L;

    private CustomerService customerService;
    @Deprecated
    private DataLogicCustomers dlCustomer;
    private CustomerInfoExt selectedCustomer;
    private CustomersView customersView;
    private PosUIModal modalContext;

    // UI Components
    private JPanel formPanel;
    private JButton m_jBtnCancel;
    private JButton m_jBtnOK;

    public JNewCustomerPanel() {
        initComponents();
        initDomainAdapters();
    }

    public JNewCustomerPanel(AppView app) {
        initComponents();
        init(app);
        initDomainAdapters();
    }

    private void initDomainAdapters() {
        setName("kriolos:customers:new-customer-panel");
        formPanel.setName("kriolos:customers:new-customer-form-container");
        m_jBtnOK.setName("kriolos:customers:btn-ok");
        m_jBtnCancel.setName("kriolos:customers:btn-cancel");
    }

    public void setModalContext(PosUIModal modalContext) {
        this.modalContext = modalContext;
    }

    public static CustomerInfoExt show(Component parent, AppView app) {
        var panel = new JNewCustomerPanel(app);
        PosUIModal modal = PosUIModal.create(parent, panel)
                .setTitle(AppLocal.getIntString("label.customer"))
                .setModal(true)
                .setResizable(false);
        panel.setModalContext(modal);
        modal.show();
        return panel.getSelectedCustomer();
    }

    private void init(AppView app) {
        if (app == null) {
            return;
        }
        try {
            customerService = app.getBean(CustomerService.class);
            dlCustomer = (customerService instanceof DataLogicCustomers)
                    ? (DataLogicCustomers) customerService
                    : app.getBean(DataLogicCustomers.class);

            DirtyManager dirty = new DirtyManager();
            customersView = new CustomersView(app, dirty);
            customersView.writeValueInsert();
            formPanel.removeAll();
            formPanel.add(customersView, BorderLayout.CENTER);

            if (getRootPane() != null) {
                getRootPane().setDefaultButton(m_jBtnOK);
            }
        } catch (BeanFactoryException ex) {
            LOGGER.log(Level.SEVERE, "Error initializing JNewCustomerPanel", ex);
        }
    }

    public CustomerInfoExt createValue() throws BasicException {
        return customersView != null ? customersView.createValue() : null;
    }

    public CustomerInfoExt getSelectedCustomer() {
        return selectedCustomer;
    }

    private void initComponents() {
        setLayout(new BorderLayout());

        formPanel = new JPanel(new BorderLayout());
        formPanel.setFont(new Font("Arial", Font.PLAIN, 14));
        formPanel.setMaximumSize(new Dimension(695, 420));
        formPanel.setPreferredSize(new Dimension(695, 420));
        add(formPanel, BorderLayout.CENTER);

        var actionsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 5));

        m_jBtnCancel = new JButton();
        m_jBtnCancel.setFont(new Font("Arial", Font.PLAIN, 12));
        var cancelIcon = getClass().getResource("/com/openbravo/images/cancel.png");
        if (cancelIcon != null) {
            m_jBtnCancel.setIcon(new ImageIcon(cancelIcon));
        }
        m_jBtnCancel.setText(AppLocal.getIntString("button.cancel"));
        m_jBtnCancel.setFocusPainted(false);
        m_jBtnCancel.setFocusable(false);
        m_jBtnCancel.setMargin(new Insets(8, 16, 8, 16));
        m_jBtnCancel.setPreferredSize(new Dimension(110, 45));
        m_jBtnCancel.setRequestFocusEnabled(false);
        m_jBtnCancel.addActionListener(this::m_jBtnCancelActionPerformed);
        actionsPanel.add(m_jBtnCancel);

        m_jBtnOK = new JButton();
        m_jBtnOK.setFont(new Font("Arial", Font.PLAIN, 12));
        var okIcon = getClass().getResource("/com/openbravo/images/ok.png");
        if (okIcon != null) {
            m_jBtnOK.setIcon(new ImageIcon(okIcon));
        }
        m_jBtnOK.setText(AppLocal.getIntString("button.ok"));
        m_jBtnOK.setFocusPainted(false);
        m_jBtnOK.setFocusable(false);
        m_jBtnOK.setMargin(new Insets(8, 16, 8, 16));
        m_jBtnOK.setPreferredSize(new Dimension(110, 45));
        m_jBtnOK.setRequestFocusEnabled(false);
        m_jBtnOK.addActionListener(this::m_jBtnOKActionPerformed);
        actionsPanel.add(m_jBtnOK);

        add(actionsPanel, BorderLayout.SOUTH);
    }

    private void m_jBtnOKActionPerformed(ActionEvent evt) {
        try {
            CustomerInfoExt customer = createValue();
            if (customer == null || customerService == null) {
                return;
            }
            String m_oId = customer.getId();

            int status = customerService.getTableCustomers().getInsertSentence().exec(customer);

            if (status > 0) {
                selectedCustomer = customerService.findCustomerInfoExtById(m_oId);
                if (modalContext != null) {
                    modalContext.setResult(selectedCustomer);
                    modalContext.close();
                }
            } else {
                MessageInf msg = new MessageInf(MessageInf.SGN_NOTICE,
                        AppLocal.getIntString("message.nosave"), "Error save");
                msg.show(this);
            }

        } catch (BasicException ex) {
            LOGGER.log(Level.SEVERE, "Error saving new customer", ex);
            MessageInf msg = new MessageInf(MessageInf.SGN_NOTICE,
                    AppLocal.getIntString("message.nosave"), ex);
            msg.show(this);
        }
    }

    private void m_jBtnCancelActionPerformed(ActionEvent evt) {
        selectedCustomer = null;
        if (modalContext != null) {
            modalContext.close();
        }
    }

    // Component Getters & Test Hooks
    public JPanel getFormPanel() {
        return formPanel;
    }

    public JButton getBtnOK() {
        return m_jBtnOK;
    }

    public JButton getBtnCancel() {
        return m_jBtnCancel;
    }

    void setCustomerService(CustomerService customerService) {
        this.customerService = customerService;
    }

    void setCustomersView(CustomersView customersView) {
        this.customersView = customersView;
    }
}
