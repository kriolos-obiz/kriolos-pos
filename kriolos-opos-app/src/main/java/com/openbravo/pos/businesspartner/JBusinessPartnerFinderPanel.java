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

package com.openbravo.pos.businesspartner;

import com.openbravo.basic.AppLocal;
import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.JImageViewer;
import com.openbravo.data.gui.modal.PosUIModal;
import com.openbravo.data.loader.QBFCompareEnum;
import com.openbravo.data.user.EditorCreator;
import com.openbravo.data.user.ListProvider;
import com.openbravo.data.user.ListProviderCreator;
import com.openbravo.editor.JEditorKeys;
import com.openbravo.editor.JEditorString;
import com.openbravo.pos.customers.CustomerInfo;
import com.openbravo.pos.customers.CustomerService;
import com.openbravo.pos.customers.DataLogicCustomers;
import com.openbravo.pos.panels.AppView;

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
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.Serial;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Programmatic Swing dialog panel for searching and selecting business partners / customer records.
 */
public class JBusinessPartnerFinderPanel extends JPanel implements EditorCreator<Object> {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final Logger LOGGER = Logger.getLogger(JBusinessPartnerFinderPanel.class.getName());

    private CustomerInfo m_BPartner;
    private ListProvider<CustomerInfo> lpr;
    private AppView appView;
    private PosUIModal modalContext;

    // UI Components
    private JLabel jLblTaxID;
    private JEditorString m_jtxtTaxID;
    private JLabel jLblSearchKey;
    private JEditorString m_jtxtSearchKey;
    private JLabel jLblName;
    private JEditorString m_jtxtName;
    private JLabel jLblPostal;
    private JEditorString m_jtxtPostal;
    private JLabel jLblPhone;
    private JEditorString m_jtxtPhone;
    private JLabel jLblEmail;
    private JEditorString m_jtxtEmail;

    private JButton jbtnReset;
    private JButton jbtnExecute;
    private JList<CustomerInfo> jListBPartner;
    private JScrollPane jScrollPane1;
    private JImageViewer jImageViewerBP;
    private JEditorKeys m_jKeys;
    private JButton jcmdCancel;
    private JButton jcmdOK;

    public JBusinessPartnerFinderPanel() {
        initComponents();
        initDomainAdapters();
    }

    public JBusinessPartnerFinderPanel(CustomerService customerService) {
        initComponents();
        init(customerService);
        initDomainAdapters();
    }

    @Deprecated
    public JBusinessPartnerFinderPanel(DataLogicCustomers dlCustomers) {
        this((CustomerService) dlCustomers);
    }

    private void initDomainAdapters() {
        setName("kriolos:bp:finder-panel");
        jbtnExecute.setName("kriolos:bp:btn-execute");
        jbtnReset.setName("kriolos:bp:btn-reset");
        jcmdOK.setName("kriolos:bp:btn-ok");
        jcmdCancel.setName("kriolos:bp:btn-cancel");
        jListBPartner.setName("kriolos:bp:list-partners");
        m_jtxtTaxID.setName("kriolos:bp:input-taxid");
        m_jtxtSearchKey.setName("kriolos:bp:input-searchkey");
        m_jtxtName.setName("kriolos:bp:input-name");
        m_jtxtPostal.setName("kriolos:bp:input-postal");
        m_jtxtPhone.setName("kriolos:bp:input-phone");
        m_jtxtEmail.setName("kriolos:bp:input-email");
        m_jKeys.setName("kriolos:bp:keys");
    }

    public void setModalContext(PosUIModal modalContext) {
        this.modalContext = modalContext;
    }

    public void setAppView(AppView appView) {
        this.appView = appView;
    }

    public static CustomerInfo show(Component parent, CustomerService customerService) {
        var panel = new JBusinessPartnerFinderPanel(customerService);
        PosUIModal modal = PosUIModal.create(parent, panel)
                .setTitle(AppLocal.getIntString("form.customertitle"))
                .setModal(true)
                .setResizable(true);

        panel.setModalContext(modal);
        modal.show();

        return panel.getSelectedCustomer();
    }

    @Deprecated
    public static CustomerInfo show(Component parent, DataLogicCustomers dlCustomers) {
        return show(parent, (CustomerService) dlCustomers);
    }

    public CustomerInfo getSelectedCustomer() {
        return m_BPartner;
    }

    public void init(CustomerService customerService) {
        jScrollPane1.getVerticalScrollBar().setPreferredSize(new Dimension(35, 35));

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

        @SuppressWarnings({"unchecked", "rawtypes", "deprecation"})
        ListProvider<CustomerInfo> provider = customerService != null
                ? new ListProviderCreator(customerService.getCustomerList(), this)
                : null;
        lpr = provider;

        jListBPartner.setCellRenderer(new BusinessPartnerListCellRenderer<>());

        if (getRootPane() != null) {
            getRootPane().setDefaultButton(jcmdOK);
        }

        m_BPartner = null;
    }

    public void search(BusinessPartner bpartner) {
        if (bpartner == null || bpartner.getName() == null || bpartner.getName().isEmpty()) {
            cleanSearch();
        } else {
            m_jtxtTaxID.setText(bpartner.getTaxid());
            m_jtxtSearchKey.setText(bpartner.getSearchkey());
            m_jtxtName.setText(bpartner.getName());
            m_jtxtPostal.setText(bpartner.getPostal());
            m_jtxtPhone.setText(bpartner.getPhone());
            m_jtxtEmail.setText(bpartner.getEmail());

            m_jtxtTaxID.activate();
            executeSearch();
        }
    }

    public void cleanSearch() {
        m_jtxtTaxID.reset();
        m_jtxtSearchKey.reset();
        m_jtxtName.reset();
        m_jtxtPostal.reset();
        m_jtxtPhone.reset();
        m_jtxtEmail.reset();

        m_jtxtTaxID.activate();

        jListBPartner.setModel(new BPListModel(new ArrayList<>()));
        m_BPartner = null;
        jImageViewerBP.setImage(null);
        jcmdOK.setEnabled(false);
    }

    public void executeSearch() {
        if (lpr == null) {
            return;
        }

        try {
            List<CustomerInfo> data = lpr.loadData();
            jListBPartner.setModel(new BPListModel(data != null ? data : new ArrayList<>()));
            if (jListBPartner.getModel().getSize() > 0) {
                jListBPartner.setSelectedIndex(0);
                m_BPartner = jListBPartner.getSelectedValue();
                if (m_BPartner != null) {
                    jImageViewerBP.setImage(m_BPartner.getImage());
                }
                jcmdOK.setEnabled(true);
            } else {
                m_BPartner = null;
                jImageViewerBP.setImage(null);
                jcmdOK.setEnabled(false);

                if (!m_jtxtName.getText().isEmpty() && appView != null) {
                    int n = JOptionPane.showConfirmDialog(
                            this,
                            AppLocal.getIntString("message.bpartnernotfound"),
                            AppLocal.getIntString("title.editor"),
                            JOptionPane.YES_NO_OPTION);

                    if (n != JOptionPane.NO_OPTION) {
                        setVisible(false);
                        appView.getAppUserView().showTask("com.openbravo.pos.customers.CustomersPanel");
                        JOptionPane.showMessageDialog(this,
                                "You must complete Account and Search Key Then Save to add to Ticket",
                                "Create Customer", JOptionPane.OK_OPTION);
                    }
                }
            }
        } catch (BasicException e) {
            LOGGER.log(Level.WARNING, "Exception executing business partner search", e);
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

        // EMail
        if (m_jtxtEmail.getText() == null || m_jtxtEmail.getText().isEmpty()) {
            afilter[10] = QBFCompareEnum.COMP_NONE;
            afilter[11] = null;
        } else {
            afilter[10] = QBFCompareEnum.COMP_RE;
            afilter[11] = "%" + m_jtxtEmail.getText() + "%";
        }

        return afilter;
    }

    private static class BPListModel extends AbstractListModel<CustomerInfo> {

        @Serial
        private static final long serialVersionUID = 1L;

        private final List<CustomerInfo> m_data;

        public BPListModel(List<CustomerInfo> data) {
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

        // Center Area: Filter inputs on North, Results in Center
        var centerContainer = new JPanel(new BorderLayout());

        // Filter Inputs Panel using GridBagLayout
        var filtersPanel = new JPanel(new GridBagLayout());
        filtersPanel.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        var gbc = new GridBagConstraints();
        gbc.insets = new Insets(3, 4, 3, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        Font labelFont = new Font("Arial", Font.PLAIN, 14);
        Font textFont = new Font("Arial", Font.PLAIN, 14);

        // Row 0: Tax ID
        jLblTaxID = new JLabel(AppLocal.getIntString("label.taxid"));
        jLblTaxID.setFont(labelFont);
        jLblTaxID.setPreferredSize(new Dimension(110, 30));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0.0;
        filtersPanel.add(jLblTaxID, gbc);

        m_jtxtTaxID = new JEditorString();
        m_jtxtTaxID.setFont(textFont);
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
        m_jtxtSearchKey.setFont(textFont);
        m_jtxtSearchKey.setPreferredSize(new Dimension(250, 30));
        gbc.gridx = 1;
        gbc.gridy = 1;
        gbc.weightx = 1.0;
        filtersPanel.add(m_jtxtSearchKey, gbc);

        // Row 2: Name
        jLblName = new JLabel(AppLocal.getIntString("label.prodname"));
        jLblName.setFont(labelFont);
        jLblName.setPreferredSize(new Dimension(110, 30));
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.weightx = 0.0;
        filtersPanel.add(jLblName, gbc);

        m_jtxtName = new JEditorString();
        m_jtxtName.setFont(textFont);
        m_jtxtName.setPreferredSize(new Dimension(250, 30));
        gbc.gridx = 1;
        gbc.gridy = 2;
        gbc.weightx = 1.0;
        filtersPanel.add(m_jtxtName, gbc);

        // Row 3: Postal
        jLblPostal = new JLabel("Postal");
        jLblPostal.setFont(labelFont);
        jLblPostal.setPreferredSize(new Dimension(110, 30));
        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.weightx = 0.0;
        filtersPanel.add(jLblPostal, gbc);

        m_jtxtPostal = new JEditorString();
        m_jtxtPostal.setFont(textFont);
        m_jtxtPostal.setPreferredSize(new Dimension(250, 30));
        gbc.gridx = 1;
        gbc.gridy = 3;
        gbc.weightx = 1.0;
        filtersPanel.add(m_jtxtPostal, gbc);

        // Row 4: Phone
        jLblPhone = new JLabel(AppLocal.getIntString("label.companytelephone"));
        jLblPhone.setFont(labelFont);
        jLblPhone.setPreferredSize(new Dimension(110, 30));
        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.weightx = 0.0;
        filtersPanel.add(jLblPhone, gbc);

        m_jtxtPhone = new JEditorString();
        m_jtxtPhone.setFont(textFont);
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
        m_jtxtEmail.setFont(textFont);
        m_jtxtEmail.setPreferredSize(new Dimension(250, 30));
        gbc.gridx = 1;
        gbc.gridy = 5;
        gbc.weightx = 1.0;
        filtersPanel.add(m_jtxtEmail, gbc);

        centerContainer.add(filtersPanel, BorderLayout.PAGE_START);

        // Results Section: Action Buttons on Top, JList on Center
        var resultsPanel = new JPanel(new BorderLayout());
        resultsPanel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        var filterButtonsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 5));

        jbtnReset = new JButton();
        jbtnReset.setFont(new Font("Arial", Font.PLAIN, 12));
        var reloadIcon = getClass().getResource("/com/openbravo/images/reload.png");
        if (reloadIcon != null) {
            jbtnReset.setIcon(new ImageIcon(reloadIcon));
        }
        jbtnReset.setText(AppLocal.getIntString("button.clean"));
        jbtnReset.setToolTipText("Clear Filter");
        jbtnReset.setFocusable(false);
        jbtnReset.setPreferredSize(new Dimension(110, 45));
        jbtnReset.addActionListener(this::jbtnResetActionPerformed);
        filterButtonsPanel.add(jbtnReset);

        jbtnExecute = new JButton();
        jbtnExecute.setFont(new Font("Arial", Font.PLAIN, 12));
        var okIcon = getClass().getResource("/com/openbravo/images/ok.png");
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

        jListBPartner = new JList<>();
        jListBPartner.setFont(new Font("Arial", Font.PLAIN, 14));
        jListBPartner.setFocusable(false);
        jListBPartner.setRequestFocusEnabled(false);
        jListBPartner.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent evt) {
                jListBPartnerMouseClicked(evt);
            }
        });
        jListBPartner.addListSelectionListener(this::jListBPartnerValueChanged);

        jScrollPane1 = new JScrollPane(jListBPartner);
        jScrollPane1.setPreferredSize(new Dimension(400, 147));
        resultsPanel.add(jScrollPane1, BorderLayout.CENTER);

        centerContainer.add(resultsPanel, BorderLayout.CENTER);
        add(centerContainer, BorderLayout.CENTER);

        // East Area: Keypad on North, Image Viewer in Center, Cancel/OK on South
        var eastContainer = new JPanel(new BorderLayout());

        m_jKeys = new JEditorKeys();
        eastContainer.add(m_jKeys, BorderLayout.NORTH);

        jImageViewerBP = new JImageViewer();
        eastContainer.add(jImageViewerBP, BorderLayout.CENTER);

        var modalActionsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 5));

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
        modalActionsPanel.add(jcmdCancel);

        jcmdOK = new JButton();
        jcmdOK.setFont(new Font("Arial", Font.PLAIN, 12));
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
        modalActionsPanel.add(jcmdOK);

        eastContainer.add(modalActionsPanel, BorderLayout.SOUTH);
        add(eastContainer, BorderLayout.LINE_END);
    }

    private void jcmdOKActionPerformed(ActionEvent evt) {
        m_BPartner = jListBPartner.getSelectedValue();
        if (modalContext != null) {
            modalContext.setResult(m_BPartner);
            modalContext.close();
        }
    }

    private void jcmdCancelActionPerformed(ActionEvent evt) {
        m_BPartner = null;
        if (modalContext != null) {
            modalContext.close();
        }
    }

    private void jbtnExecuteActionPerformed(ActionEvent evt) {
        m_BPartner = null;
        executeSearch();
    }

    private void jListBPartnerValueChanged(ListSelectionEvent evt) {
        m_BPartner = jListBPartner.getSelectedValue();
        if (m_BPartner != null) {
            jImageViewerBP.setImage(m_BPartner.getImage());
        } else {
            jImageViewerBP.setImage(null);
        }
        jcmdOK.setEnabled(m_BPartner != null);
    }

    private void jListBPartnerMouseClicked(MouseEvent evt) {
        if (evt.getClickCount() == 2 && jListBPartner.getSelectedValue() != null) {
            m_BPartner = jListBPartner.getSelectedValue();
            if (m_BPartner != null) {
                jImageViewerBP.setImage(m_BPartner.getImage());
            }
            if (modalContext != null) {
                modalContext.setResult(m_BPartner);
                modalContext.close();
            }
        }
    }

    private void jbtnResetActionPerformed(ActionEvent evt) {
        cleanSearch();
    }

    // Component Getters for Automation & Testing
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

    public JList<CustomerInfo> getBPartnerList() {
        return jListBPartner;
    }

    public JEditorString getTxtTaxID() {
        return m_jtxtTaxID;
    }

    public JEditorString getTxtSearchKey() {
        return m_jtxtSearchKey;
    }

    public JEditorString getTxtName() {
        return m_jtxtName;
    }

    public JEditorString getTxtPostal() {
        return m_jtxtPostal;
    }

    public JEditorString getTxtPhone() {
        return m_jtxtPhone;
    }

    public JEditorString getTxtEmail() {
        return m_jtxtEmail;
    }

    public JImageViewer getImageViewer() {
        return jImageViewerBP;
    }

    public JEditorKeys getEditorKeys() {
        return m_jKeys;
    }

    public ListProvider<CustomerInfo> getListProvider() {
        return lpr;
    }

    public void setListProvider(ListProvider<CustomerInfo> lpr) {
        this.lpr = lpr;
    }
}
