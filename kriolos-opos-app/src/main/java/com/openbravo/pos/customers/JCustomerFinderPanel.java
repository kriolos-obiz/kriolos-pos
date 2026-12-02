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

import com.openbravo.pos.businesspartner.BusinessPartnerListCellRenderer;
import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.modal.PosUIModal;
import com.openbravo.data.gui.JImageViewer;
import com.openbravo.data.loader.QBFCompareEnum;
import com.openbravo.data.user.EditorCreator;
import com.openbravo.data.user.ListProvider;
import com.openbravo.data.user.ListProviderCreator;
import com.openbravo.editor.JEditorKeys;
import com.openbravo.editor.JEditorString;
import com.openbravo.basic.AppLocal;
import com.openbravo.pos.panels.AppView;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.Serial;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.AbstractListModel;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.event.ListSelectionEvent;

/**
 * Panel-First modal for searching and selecting customers, managed via {@link PosUIModal}.
 * Fully modernized with pure programmatic Swing layout (zero NetBeans form coupling).
 *
 * @author KriolOS
 */
public class JCustomerFinderPanel extends JPanel implements EditorCreator<Object> {

    @Serial
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(JCustomerFinderPanel.class.getName());

    private CustomerInfo m_ReturnCustomer;
    private ListProvider<CustomerInfo> lpr;
    private AppView appView;
    private PosUIModal modalContext;

    // Visual Controls
    private JEditorKeys m_jKeys;
    private JImageViewer jImageViewerCustomer;
    private JEditorString m_jtxtTaxID;
    private JEditorString m_jtxtSearchKey;
    private JEditorString m_jtxtPostal;
    private JEditorString m_jtxtName;
    private JEditorString m_jtxtPhone;
    private JEditorString m_jtxtEmail;

    private JLabel jLblTaxID;
    private JLabel jLblSearchKey;
    private JLabel jLblPostal;
    private JLabel jLblName;
    private JLabel jLblPhone;
    private JLabel jLblEmail;

    private JList<CustomerInfo> jListCustomers;
    private JScrollPane jScrollPane1;
    private JButton jbtnReset;
    private JButton jbtnExecute;
    private JButton jcmdCancel;
    private JButton jcmdOK;

    public JCustomerFinderPanel() {
        initComponents();
        initDomainAdapters();
    }

    public JCustomerFinderPanel(CustomerService customerService) {
        initComponents();
        init(customerService);
        initDomainAdapters();
        cleanSearch();
    }

    /**
     * @deprecated Use {@link #JCustomerFinderPanel(CustomerService)} instead.
     */
    @Deprecated
    public JCustomerFinderPanel(DataLogicCustomers dlCustomers) {
        this((CustomerService) dlCustomers);
    }

    private void initDomainAdapters() {
        setName("kriolos:customers:finder-panel");
        jbtnExecute.setName("kriolos:customers:btn-execute");
        jbtnReset.setName("kriolos:customers:btn-reset");
        jcmdOK.setName("kriolos:customers:btn-ok");
        jcmdCancel.setName("kriolos:customers:btn-cancel");
        jListCustomers.setName("kriolos:customers:list-customers");

        m_jtxtTaxID.setName("kriolos:customers:input-taxid");
        m_jtxtSearchKey.setName("kriolos:customers:input-searchkey");
        m_jtxtPostal.setName("kriolos:customers:input-postal");
        m_jtxtName.setName("kriolos:customers:input-name");
        m_jtxtPhone.setName("kriolos:customers:input-phone");
        m_jtxtEmail.setName("kriolos:customers:input-email");
        jImageViewerCustomer.setName("kriolos:customers:image-viewer");
        m_jKeys.setName("kriolos:customers:keys");
    }

    public void setModalContext(PosUIModal modalContext) {
        this.modalContext = modalContext;
    }

    public static CustomerInfo show(Component parent, CustomerService customerService) {
        return show(parent, customerService, null);
    }

    public static CustomerInfo show(Component parent, CustomerService customerService, CustomerInfo initialCustomer) {
        JCustomerFinderPanel panel = new JCustomerFinderPanel(customerService);
        if (initialCustomer != null) {
            panel.search(initialCustomer);
        }
        PosUIModal modal = PosUIModal.create(parent, panel)
                .setTitle(AppLocal.getIntString("form.customertitle"))
                .setPreferredSize(new Dimension(758, 634))
                .setModal(true)
                .setResizable(true);
        panel.setModalContext(modal);
        modal.show();
        return panel.getSelectedCustomer();
    }

    /**
     * @deprecated Use {@link #show(Component, CustomerService)} instead.
     */
    @Deprecated
    public static CustomerInfo show(Component parent, DataLogicCustomers dlCustomers) {
        return show(parent, (CustomerService) dlCustomers, null);
    }

    /**
     * @deprecated Use {@link #show(Component, CustomerService, CustomerInfo)} instead.
     */
    @Deprecated
    public static CustomerInfo show(Component parent, DataLogicCustomers dlCustomers, CustomerInfo initialCustomer) {
        return show(parent, (CustomerService) dlCustomers, initialCustomer);
    }

    public void searchKey() {
        jbtnExecute.setMnemonic(KeyEvent.VK_E);
        executeSearch();
    }

    public void resetKey() {
        jbtnReset.setMnemonic(KeyEvent.VK_R);
        m_jtxtTaxID.reset();
        m_jtxtSearchKey.reset();
        m_jtxtName.reset();
        m_jtxtPostal.reset();
        m_jtxtPhone.reset();
        m_jtxtEmail.reset();
        m_jtxtTaxID.activate();

        cleanSearch();
    }

    public void setAppView(AppView appView) {
        this.appView = appView;
    }

    public CustomerInfo getSelectedCustomer() {
        return m_ReturnCustomer;
    }

    private void init(CustomerService customerService) {
        m_jtxtTaxID.addEditorKeys(m_jKeys);
        m_jtxtSearchKey.addEditorKeys(m_jKeys);
        m_jtxtName.addEditorKeys(m_jKeys);
        m_jtxtPostal.addEditorKeys(m_jKeys);
        m_jtxtPhone.addEditorKeys(m_jKeys);
        m_jtxtEmail.addEditorKeys(m_jKeys);

        m_jtxtTaxID.reset();
        m_jtxtSearchKey.reset();
        m_jtxtName.reset();
        m_jtxtPostal.reset();
        m_jtxtPhone.reset();
        m_jtxtEmail.reset();

        m_jtxtTaxID.activate();

        if (customerService != null) {
            @SuppressWarnings({"unchecked", "rawtypes", "deprecation"})
            ListProvider<CustomerInfo> provider = new ListProviderCreator(customerService.getCustomerList(), this);
            lpr = provider;
        }

        jListCustomers.setCellRenderer(new BusinessPartnerListCellRenderer<>());

        if (getRootPane() != null) {
            getRootPane().setDefaultButton(jcmdOK);
        }

        m_ReturnCustomer = null;
    }

    @Deprecated
    private void init(DataLogicCustomers dlCustomers) {
        init((CustomerService) dlCustomers);
    }

    public void search(CustomerInfo customer) {
        if (customer == null || customer.getName() == null || customer.getName().isEmpty()) {
            m_jtxtTaxID.reset();
            m_jtxtSearchKey.reset();
            m_jtxtName.reset();
            m_jtxtPostal.reset();
            m_jtxtPhone.reset();
            m_jtxtEmail.reset();

            m_jtxtTaxID.activate();

            cleanSearch();
        } else {
            m_jtxtTaxID.setText(customer.getTaxid());
            m_jtxtSearchKey.setText(customer.getSearchkey());
            m_jtxtName.setText(customer.getName());
            m_jtxtPostal.setText(customer.getPostal());
            m_jtxtPhone.setText(customer.getPhone());
            m_jtxtEmail.setText(customer.getEmail());

            m_jtxtTaxID.activate();

            executeSearch();
        }
    }

    private void cleanSearch() {
        m_jtxtTaxID.setText("");
        m_jtxtSearchKey.setText("");
        m_jtxtName.setText("");
        m_jtxtPostal.setText("");
        m_jtxtPhone.setText("");
        m_jtxtEmail.setText("");
        jListCustomers.setModel(new CustomerInfoListModel(new ArrayList<>()));
    }

    /**
     * This method actions the customer data search.
     */
    public void executeSearch() {
        if (lpr == null) {
            return;
        }

        try {
            jListCustomers.setModel(new CustomerInfoListModel(lpr.loadData()));
            if (jListCustomers.getModel().getSize() > 0) {
                jListCustomers.setSelectedIndex(0);
            } else {
                if (!m_jtxtName.getText().isEmpty()) {
                    int n = JOptionPane.showConfirmDialog(
                            null,
                            AppLocal.getIntString("message.customernotfound"),
                            AppLocal.getIntString("title.editor"),
                            JOptionPane.YES_NO_OPTION);

                    if (n != 1) {
                        if (modalContext != null) {
                            modalContext.close();
                        }
                        if (appView != null) {
                            appView.getAppUserView().showTask("com.openbravo.pos.customers.CustomersPanel");
                        } else {
                            JOptionPane.showMessageDialog(this,
                                    "You must complete Account to add to Ticket",
                                    "Create Supplier", JOptionPane.OK_OPTION);
                        }
                    }
                }
            }
        } catch (BasicException ex) {
            LOGGER.log(Level.WARNING, "Exception search: ", ex);
        }
    }

    @Override
    public Object createValue() throws BasicException {
        Object[] afilter = new Object[12];

        // TaxID
        if (m_jtxtTaxID.getText() == null || m_jtxtTaxID.getText().isEmpty()) {
            afilter[0] = QBFCompareEnum.COMP_NONE;
            afilter[1] = null;
        } else {
            afilter[0] = QBFCompareEnum.COMP_RE;
            afilter[1] = "%" + m_jtxtTaxID.getText() + "%";
        }

        // SearchKey
        if (m_jtxtSearchKey.getText() == null || m_jtxtSearchKey.getText().isEmpty()) {
            afilter[2] = QBFCompareEnum.COMP_NONE;
            afilter[3] = null;
        } else {
            afilter[2] = QBFCompareEnum.COMP_RE;
            afilter[3] = "%" + m_jtxtSearchKey.getText() + "%";
        }

        // Name
        if (m_jtxtName.getText() == null || m_jtxtName.getText().isEmpty()) {
            afilter[4] = QBFCompareEnum.COMP_NONE;
            afilter[5] = null;
        } else {
            afilter[4] = QBFCompareEnum.COMP_RE;
            afilter[5] = "%" + m_jtxtName.getText() + "%";
        }

        // Postal
        if (m_jtxtPostal.getText() == null || m_jtxtPostal.getText().isEmpty()) {
            afilter[6] = QBFCompareEnum.COMP_NONE;
            afilter[7] = null;
        } else {
            afilter[6] = QBFCompareEnum.COMP_RE;
            afilter[7] = "%" + m_jtxtPostal.getText() + "%";
        }

        // Phone
        if (m_jtxtPhone.getText() == null || m_jtxtPhone.getText().isEmpty()) {
            afilter[8] = QBFCompareEnum.COMP_NONE;
            afilter[9] = null;
        } else {
            afilter[8] = QBFCompareEnum.COMP_RE;
            afilter[9] = "%" + m_jtxtPhone.getText() + "%";
        }

        // Email
        if (m_jtxtEmail.getText() == null || m_jtxtEmail.getText().isEmpty()) {
            afilter[10] = QBFCompareEnum.COMP_NONE;
            afilter[11] = null;
        } else {
            afilter[10] = QBFCompareEnum.COMP_RE;
            afilter[11] = "%" + m_jtxtEmail.getText() + "%";
        }

        return afilter;
    }

    private static class CustomerInfoListModel extends AbstractListModel<CustomerInfo> {

        @Serial
        private static final long serialVersionUID = 1L;

        private final List<CustomerInfo> m_data;

        public CustomerInfoListModel(List<CustomerInfo> data) {
            m_data = data != null ? data : new ArrayList<>();
        }

        @Override
        public CustomerInfo getElementAt(int index) {
            return m_data.get(index);
        }

        @Override
        public int getSize() {
            return m_data.size();
        }
    }

    private void initComponents() {
        setLayout(new BorderLayout());

        // Right side panel (East / LINE_END): Touch Keypad + Image Viewer + OK/Cancel Buttons
        var rightPanel = new JPanel(new BorderLayout());

        m_jKeys = new JEditorKeys();
        rightPanel.add(m_jKeys, BorderLayout.NORTH);

        jImageViewerCustomer = new JImageViewer();
        rightPanel.add(jImageViewerCustomer, BorderLayout.CENTER);

        var actionButtonsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 5));

        jcmdCancel = new JButton();
        jcmdCancel.setFont(new Font("Arial", Font.PLAIN, 12));
        var cancelIcon = getClass().getResource("/com/openbravo/images/cancel.png");
        if (cancelIcon != null) {
            jcmdCancel.setIcon(new ImageIcon(cancelIcon));
        }
        jcmdCancel.setText(AppLocal.getIntString("button.cancel"));
        jcmdCancel.setFocusPainted(false);
        jcmdCancel.setFocusable(false);
        jcmdCancel.setMargin(new Insets(8, 16, 8, 16));
        jcmdCancel.setPreferredSize(new Dimension(110, 45));
        jcmdCancel.setRequestFocusEnabled(false);
        jcmdCancel.addActionListener(this::jcmdCancelActionPerformed);
        actionButtonsPanel.add(jcmdCancel);

        jcmdOK = new JButton();
        jcmdOK.setFont(new Font("Arial", Font.PLAIN, 12));
        var okIcon = getClass().getResource("/com/openbravo/images/ok.png");
        if (okIcon != null) {
            jcmdOK.setIcon(new ImageIcon(okIcon));
        }
        jcmdOK.setText(AppLocal.getIntString("button.ok"));
        jcmdOK.setEnabled(false);
        jcmdOK.setFocusPainted(false);
        jcmdOK.setFocusable(false);
        jcmdOK.setMargin(new Insets(8, 16, 8, 16));
        jcmdOK.setPreferredSize(new Dimension(110, 45));
        jcmdOK.setRequestFocusEnabled(false);
        jcmdOK.addActionListener(this::jcmdOKActionPerformed);
        actionButtonsPanel.add(jcmdOK);

        var rightFooterPanel = new JPanel(new BorderLayout());
        rightFooterPanel.add(actionButtonsPanel, BorderLayout.LINE_END);
        rightPanel.add(rightFooterPanel, BorderLayout.PAGE_END);

        add(rightPanel, BorderLayout.LINE_END);

        // Center panel (Filter inputs + Results list)
        var centerContainer = new JPanel(new BorderLayout());
        centerContainer.setPreferredSize(new Dimension(450, 0));

        // Filter fields grid
        var filtersPanel = new JPanel(new GridBagLayout());
        filtersPanel.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        var gbc = new GridBagConstraints();
        gbc.insets = new Insets(3, 4, 3, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        Font labelFont = new Font("Arial", Font.PLAIN, 14);
        Font editorFont = new Font("Arial", Font.PLAIN, 14);

        // Row 0: TaxID
        jLblTaxID = new JLabel(AppLocal.getIntString("label.taxid"));
        jLblTaxID.setFont(labelFont);
        jLblTaxID.setPreferredSize(new Dimension(110, 30));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0.0;
        filtersPanel.add(jLblTaxID, gbc);

        m_jtxtTaxID = new JEditorString();
        m_jtxtTaxID.setFont(editorFont);
        m_jtxtTaxID.setPreferredSize(new Dimension(250, 30));
        gbc.gridx = 1;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        filtersPanel.add(m_jtxtTaxID, gbc);

        // Row 1: Search Key
        jLblSearchKey = new JLabel(AppLocal.getIntString("label.searchkey"));
        jLblSearchKey.setFont(labelFont);
        jLblSearchKey.setPreferredSize(new Dimension(110, 30));
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0.0;
        filtersPanel.add(jLblSearchKey, gbc);

        m_jtxtSearchKey = new JEditorString();
        m_jtxtSearchKey.setFont(editorFont);
        m_jtxtSearchKey.setPreferredSize(new Dimension(250, 30));
        gbc.gridx = 1;
        gbc.gridy = 1;
        gbc.weightx = 1.0;
        filtersPanel.add(m_jtxtSearchKey, gbc);

        // Row 2: Postal
        jLblPostal = new JLabel(AppLocal.getIntString("label.postal"));
        jLblPostal.setFont(labelFont);
        jLblPostal.setPreferredSize(new Dimension(110, 30));
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.weightx = 0.0;
        filtersPanel.add(jLblPostal, gbc);

        m_jtxtPostal = new JEditorString();
        m_jtxtPostal.setFont(editorFont);
        m_jtxtPostal.setPreferredSize(new Dimension(250, 30));
        gbc.gridx = 1;
        gbc.gridy = 2;
        gbc.weightx = 1.0;
        filtersPanel.add(m_jtxtPostal, gbc);

        // Row 3: Name
        jLblName = new JLabel(AppLocal.getIntString("label.prodname"));
        jLblName.setFont(labelFont);
        jLblName.setPreferredSize(new Dimension(110, 30));
        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.weightx = 0.0;
        filtersPanel.add(jLblName, gbc);

        m_jtxtName = new JEditorString();
        m_jtxtName.setFont(editorFont);
        m_jtxtName.setPreferredSize(new Dimension(250, 30));
        gbc.gridx = 1;
        gbc.gridy = 3;
        gbc.weightx = 1.0;
        filtersPanel.add(m_jtxtName, gbc);

        // Row 4: Phone
        jLblPhone = new JLabel(AppLocal.getIntString("label.companytelephone"));
        jLblPhone.setFont(labelFont);
        jLblPhone.setPreferredSize(new Dimension(110, 30));
        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.weightx = 0.0;
        filtersPanel.add(jLblPhone, gbc);

        m_jtxtPhone = new JEditorString();
        m_jtxtPhone.setFont(editorFont);
        m_jtxtPhone.setPreferredSize(new Dimension(250, 30));
        gbc.gridx = 1;
        gbc.gridy = 4;
        gbc.weightx = 1.0;
        filtersPanel.add(m_jtxtPhone, gbc);

        // Row 5: Email
        jLblEmail = new JLabel(AppLocal.getIntString("label.companyemail"));
        jLblEmail.setFont(labelFont);
        jLblEmail.setPreferredSize(new Dimension(110, 30));
        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.weightx = 0.0;
        filtersPanel.add(jLblEmail, gbc);

        m_jtxtEmail = new JEditorString();
        m_jtxtEmail.setFont(editorFont);
        m_jtxtEmail.setPreferredSize(new Dimension(250, 30));
        gbc.gridx = 1;
        gbc.gridy = 5;
        gbc.weightx = 1.0;
        filtersPanel.add(m_jtxtEmail, gbc);

        centerContainer.add(filtersPanel, BorderLayout.PAGE_START);

        // Results area panel (Buttons on North, JList on Center)
        var resultsPanel = new JPanel(new BorderLayout());
        resultsPanel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        var filterButtonsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 5));

        jbtnReset = new JButton();
        jbtnReset.setFont(new Font("Arial", Font.PLAIN, 12));
        var reloadIcon = getClass().getResource("/com/openbravo/images/reload.png");
        if (reloadIcon != null) {
            jbtnReset.setIcon(new ImageIcon(reloadIcon));
        }
        jbtnReset.setText(AppLocal.getIntString("button.reset"));
        jbtnReset.setToolTipText("Clear Filter");
        jbtnReset.setActionCommand("Reset ");
        jbtnReset.setFocusable(false);
        jbtnReset.setPreferredSize(new Dimension(110, 45));
        jbtnReset.addActionListener(this::jbtnResetActionPerformed);
        filterButtonsPanel.add(jbtnReset);

        jbtnExecute = new JButton();
        jbtnExecute.setFont(new Font("Arial", Font.PLAIN, 12));
        if (okIcon != null) {
            jbtnExecute.setIcon(new ImageIcon(okIcon));
        }
        jbtnExecute.setText(AppLocal.getIntString("button.executefilter"));
        jbtnExecute.setToolTipText("Execute Filter");
        jbtnExecute.setFocusPainted(false);
        jbtnExecute.setPreferredSize(new Dimension(110, 45));
        jbtnExecute.addActionListener(this::jbtnExecuteActionPerformed);
        filterButtonsPanel.add(jbtnExecute);

        resultsPanel.add(filterButtonsPanel, BorderLayout.PAGE_START);

        jListCustomers = new JList<>();
        jListCustomers.setFont(new Font("Arial", Font.PLAIN, 14));
        jListCustomers.setFocusable(false);
        jListCustomers.setRequestFocusEnabled(false);
        jListCustomers.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent evt) {
                jListCustomersMouseClicked(evt);
            }
        });
        jListCustomers.addListSelectionListener(this::jListCustomersValueChanged);

        jScrollPane1 = new JScrollPane(jListCustomers);
        jScrollPane1.setPreferredSize(new Dimension(400, 147));
        jScrollPane1.getVerticalScrollBar().setPreferredSize(new Dimension(35, 35));
        resultsPanel.add(jScrollPane1, BorderLayout.CENTER);

        centerContainer.add(resultsPanel, BorderLayout.CENTER);

        add(centerContainer, BorderLayout.CENTER);
    }

    private void jcmdOKActionPerformed(ActionEvent evt) {
        m_ReturnCustomer = jListCustomers.getSelectedValue();
        if (modalContext != null) {
            modalContext.setResult(m_ReturnCustomer);
            modalContext.close();
        }
    }

    private void jcmdCancelActionPerformed(ActionEvent evt) {
        m_ReturnCustomer = null;
        if (modalContext != null) {
            modalContext.close();
        }
    }

    private void jbtnExecuteActionPerformed(ActionEvent evt) {
        m_ReturnCustomer = null;
        executeSearch();
    }

    private void jListCustomersValueChanged(ListSelectionEvent evt) {
        m_ReturnCustomer = jListCustomers.getSelectedValue();

        if (m_ReturnCustomer != null) {
            jImageViewerCustomer.setImage(m_ReturnCustomer.getImage());
        }

        jcmdOK.setEnabled(jListCustomers.getSelectedValue() != null);
    }

    private void jListCustomersMouseClicked(MouseEvent evt) {
        m_ReturnCustomer = jListCustomers.getSelectedValue();

        if (m_ReturnCustomer != null) {
            jImageViewerCustomer.setImage(m_ReturnCustomer.getImage());
        }

        if (evt.getClickCount() == 2 && m_ReturnCustomer != null) {
            if (modalContext != null) {
                modalContext.setResult(m_ReturnCustomer);
                modalContext.close();
            }
        }
    }

    private void jbtnResetActionPerformed(ActionEvent evt) {
        resetKey();
    }

    // Component Getters for Verification & Automation
    public JButton getBtnExecute() {
        return jbtnExecute;
    }

    public JButton getBtnReset() {
        return jbtnReset;
    }

    public JButton getCmdOK() {
        return jcmdOK;
    }

    public JButton getCmdCancel() {
        return jcmdCancel;
    }

    public JList<CustomerInfo> getCustomerList() {
        return jListCustomers;
    }

    public JEditorString getTxtTaxID() {
        return m_jtxtTaxID;
    }

    public JEditorString getTxtSearchKey() {
        return m_jtxtSearchKey;
    }

    public JEditorString getTxtPostal() {
        return m_jtxtPostal;
    }

    public JEditorString getTxtName() {
        return m_jtxtName;
    }

    public JEditorString getTxtPhone() {
        return m_jtxtPhone;
    }

    public JEditorString getTxtEmail() {
        return m_jtxtEmail;
    }

    public JEditorKeys getEditorKeys() {
        return m_jKeys;
    }

    public JImageViewer getImageViewer() {
        return jImageViewerCustomer;
    }
}
