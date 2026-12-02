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

package com.openbravo.pos.suppliers;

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
 * Panel-First modal for searching and selecting suppliers, managed via {@link PosUIModal}.
 * Modernized with pure programmatic Swing layout (zero NetBeans form coupling).
 *
 * @author KriolOS
 */
public class JSupplierFinderPanel extends JPanel implements EditorCreator<Object> {

    @Serial
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(JSupplierFinderPanel.class.getName());

    private SupplierInfo m_ReturnSupplier;
    private ListProvider<SupplierInfo> lpr;
    private AppView appView;
    private PosUIModal modalContext;

    // Visual Controls
    private JEditorKeys m_jKeys;
    private JImageViewer jImageViewerSupplier;
    private JEditorString m_jtxtTaxID;
    private JEditorString m_jtxtSearchKey;
    private JEditorString m_jtxtPostal;
    private JEditorString m_jtxtName;
    private JEditorString m_jtxtPhone;
    private JEditorString m_jtxtName2; // Email input

    private JLabel jLblTaxID;
    private JLabel jLblSearchKey;
    private JLabel jLblPostal;
    private JLabel jLblName;
    private JLabel jLblPhone;
    private JLabel jLblEmail;

    private JList<SupplierInfo> jListSuppliers;
    private JScrollPane jScrollPane1;
    private JButton jbtnReset;
    private JButton jbtnExecute;
    private JButton jcmdCancel;
    private JButton jcmdOK;

    public JSupplierFinderPanel() {
        initComponents();
        initDomainAdapters();
    }

    public JSupplierFinderPanel(SupplierService supplierService) {
        initComponents();
        init(supplierService);
        initDomainAdapters();
        cleanSearch();
    }

    /**
     * @deprecated Use {@link #JSupplierFinderPanel(SupplierService)} instead.
     */
    @Deprecated
    public JSupplierFinderPanel(DataLogicSuppliers dlSuppliers) {
        this((SupplierService) dlSuppliers);
    }

    private void initDomainAdapters() {
        setName("kriolos:suppliers:finder-panel");
        jbtnExecute.setName("kriolos:suppliers:btn-execute");
        jbtnReset.setName("kriolos:suppliers:btn-reset");
        jcmdOK.setName("kriolos:suppliers:btn-ok");
        jcmdCancel.setName("kriolos:suppliers:btn-cancel");
        jListSuppliers.setName("kriolos:suppliers:list-suppliers");

        m_jtxtTaxID.setName("kriolos:suppliers:input-taxid");
        m_jtxtSearchKey.setName("kriolos:suppliers:input-searchkey");
        m_jtxtPostal.setName("kriolos:suppliers:input-postal");
        m_jtxtName.setName("kriolos:suppliers:input-name");
        m_jtxtPhone.setName("kriolos:suppliers:input-phone");
        m_jtxtName2.setName("kriolos:suppliers:input-email");
        jImageViewerSupplier.setName("kriolos:suppliers:image-viewer");
        m_jKeys.setName("kriolos:suppliers:keys");
    }

    public void setModalContext(PosUIModal modalContext) {
        this.modalContext = modalContext;
    }

    public static SupplierInfo show(Component parent, SupplierService supplierService) {
        return show(parent, supplierService, null);
    }

    public static SupplierInfo show(Component parent, SupplierService supplierService, SupplierInfo initialSupplier) {
        JSupplierFinderPanel panel = new JSupplierFinderPanel(supplierService);
        if (initialSupplier != null) {
            panel.search(initialSupplier);
        }
        PosUIModal modal = PosUIModal.create(parent, panel)
                .setTitle(AppLocal.getIntString("form.supplierstitle"))
                .setPreferredSize(new Dimension(758, 634))
                .setModal(true)
                .setResizable(true);
        panel.setModalContext(modal);
        modal.show();
        return panel.getSelectedSupplier();
    }

    /**
     * @deprecated Use {@link #show(Component, SupplierService)} instead.
     */
    @Deprecated
    public static SupplierInfo show(Component parent, DataLogicSuppliers dlSuppliers) {
        return show(parent, (SupplierService) dlSuppliers, null);
    }

    /**
     * @deprecated Use {@link #show(Component, SupplierService, SupplierInfo)} instead.
     */
    @Deprecated
    public static SupplierInfo show(Component parent, DataLogicSuppliers dlSuppliers, SupplierInfo initialSupplier) {
        return show(parent, (SupplierService) dlSuppliers, initialSupplier);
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
        m_jtxtName2.reset();
        m_jtxtTaxID.activate();

        cleanSearch();
    }

    public void setAppView(AppView appView) {
        this.appView = appView;
    }

    public SupplierInfo getSelectedSupplier() {
        return m_ReturnSupplier;
    }

    private void init(SupplierService dlSuppliers) {
        jImageViewerSupplier.setVisible(false);

        m_jtxtTaxID.addEditorKeys(m_jKeys);
        m_jtxtSearchKey.addEditorKeys(m_jKeys);
        m_jtxtName.addEditorKeys(m_jKeys);
        m_jtxtPostal.addEditorKeys(m_jKeys);
        m_jtxtPhone.addEditorKeys(m_jKeys);
        m_jtxtName2.addEditorKeys(m_jKeys);

        m_jtxtTaxID.reset();
        m_jtxtSearchKey.reset();
        m_jtxtName.reset();
        m_jtxtPostal.reset();
        m_jtxtPhone.reset();
        m_jtxtName2.reset();

        m_jtxtTaxID.activate();

        if (dlSuppliers != null) {
            lpr = new ListProviderCreator<>(dlSuppliers.getSupplierList(), this);
        }

        jListSuppliers.setCellRenderer(new SupplierRenderer());

        if (getRootPane() != null) {
            getRootPane().setDefaultButton(jcmdOK);
        }

        m_ReturnSupplier = null;
    }

    public void search(SupplierInfo supplier) {
        if (supplier == null || supplier.getName() == null || supplier.getName().isEmpty()) {
            m_jtxtTaxID.reset();
            m_jtxtSearchKey.reset();
            m_jtxtName.reset();
            m_jtxtPostal.reset();
            m_jtxtPhone.reset();
            m_jtxtName2.reset();

            m_jtxtTaxID.activate();

            cleanSearch();
        } else {
            m_jtxtTaxID.setText(supplier.getTaxid());
            m_jtxtSearchKey.setText(supplier.getSearchkey());
            m_jtxtName.setText(supplier.getName());
            m_jtxtPostal.setText(supplier.getPostal());
            m_jtxtPhone.setText(supplier.getPhone());
            m_jtxtName2.setText(supplier.getEmail());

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
        m_jtxtName2.setText("");

        jListSuppliers.setModel(new MyListData(new ArrayList<>()));
    }

    public void executeSearch() {
        if (lpr == null) {
            return;
        }

        try {
            jListSuppliers.setModel(new MyListData(lpr.loadData()));
            if (jListSuppliers.getModel().getSize() > 0) {
                jListSuppliers.setSelectedIndex(0);
            } else {
                if (!m_jtxtName.getText().isEmpty()) {
                    int n = JOptionPane.showConfirmDialog(
                            null,
                            AppLocal.getIntString("message.suppliernotfound"),
                            AppLocal.getIntString("title.editor"),
                            JOptionPane.YES_NO_OPTION);

                    if (n != 1) {
                        if (modalContext != null) {
                            modalContext.close();
                        }
                        if (appView != null && appView.getAppUserView() != null) {
                            appView.getAppUserView().showTask("com.openbravo.pos.suppliers.SuppliersPanel");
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

        // Email (m_jtxtName2)
        if (m_jtxtName2.getText() == null || m_jtxtName2.getText().isEmpty()) {
            afilter[10] = QBFCompareEnum.COMP_NONE;
            afilter[11] = null;
        } else {
            afilter[10] = QBFCompareEnum.COMP_RE;
            afilter[11] = "%" + m_jtxtName2.getText() + "%";
        }

        return afilter;
    }

    private static class MyListData extends AbstractListModel<SupplierInfo> {

        @Serial
        private static final long serialVersionUID = 1L;

        private final List<SupplierInfo> m_data;

        public MyListData(List<SupplierInfo> data) {
            m_data = data != null ? data : new ArrayList<>();
        }

        @Override
        public SupplierInfo getElementAt(int index) {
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

        jImageViewerSupplier = new JImageViewer();
        rightPanel.add(jImageViewerSupplier, BorderLayout.CENTER);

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
        jLblTaxID.setPreferredSize(new Dimension(100, 30));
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
        jLblSearchKey.setPreferredSize(new Dimension(100, 30));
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
        jLblPostal.setPreferredSize(new Dimension(100, 30));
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
        jLblName = new JLabel(AppLocal.getIntString("label.name"));
        jLblName.setFont(labelFont);
        jLblName.setPreferredSize(new Dimension(100, 30));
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
        jLblPhone = new JLabel(AppLocal.getIntString("label.phone"));
        jLblPhone.setFont(labelFont);
        jLblPhone.setPreferredSize(new Dimension(100, 30));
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
        jLblEmail = new JLabel(AppLocal.getIntString("label.email"));
        jLblEmail.setFont(labelFont);
        jLblEmail.setPreferredSize(new Dimension(100, 30));
        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.weightx = 0.0;
        filtersPanel.add(jLblEmail, gbc);

        m_jtxtName2 = new JEditorString();
        m_jtxtName2.setFont(editorFont);
        m_jtxtName2.setPreferredSize(new Dimension(250, 30));
        gbc.gridx = 1;
        gbc.gridy = 5;
        gbc.weightx = 1.0;
        filtersPanel.add(m_jtxtName2, gbc);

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

        jListSuppliers = new JList<>();
        jListSuppliers.setFont(new Font("Arial", Font.PLAIN, 14));
        jListSuppliers.setFocusable(false);
        jListSuppliers.setRequestFocusEnabled(false);
        jListSuppliers.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent evt) {
                jListSuppliersMouseClicked(evt);
            }
        });
        jListSuppliers.addListSelectionListener(this::jListSuppliersValueChanged);

        jScrollPane1 = new JScrollPane(jListSuppliers);
        jScrollPane1.setPreferredSize(new Dimension(400, 147));
        jScrollPane1.getVerticalScrollBar().setPreferredSize(new Dimension(35, 35));
        resultsPanel.add(jScrollPane1, BorderLayout.CENTER);

        centerContainer.add(resultsPanel, BorderLayout.CENTER);

        add(centerContainer, BorderLayout.CENTER);
    }

    private void jcmdOKActionPerformed(ActionEvent evt) {
        m_ReturnSupplier = jListSuppliers.getSelectedValue();
        if (modalContext != null) {
            modalContext.setResult(m_ReturnSupplier);
            modalContext.close();
        }
    }

    private void jcmdCancelActionPerformed(ActionEvent evt) {
        m_ReturnSupplier = null;
        if (modalContext != null) {
            modalContext.close();
        }
    }

    private void jbtnExecuteActionPerformed(ActionEvent evt) {
        m_ReturnSupplier = null;
        executeSearch();
    }

    private void jListSuppliersValueChanged(ListSelectionEvent evt) {
        m_ReturnSupplier = jListSuppliers.getSelectedValue();

        if (m_ReturnSupplier != null) {
            jImageViewerSupplier.setImage(m_ReturnSupplier.getImage());
        }

        jcmdOK.setEnabled(jListSuppliers.getSelectedValue() != null);
    }

    private void jListSuppliersMouseClicked(MouseEvent evt) {
        m_ReturnSupplier = jListSuppliers.getSelectedValue();

        if (m_ReturnSupplier != null) {
            jImageViewerSupplier.setImage(m_ReturnSupplier.getImage());
        }

        if (evt.getClickCount() == 2 && jListSuppliers.getSelectedValue() != null) {
            jcmdOKActionPerformed(null);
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

    public JList<SupplierInfo> getSupplierList() {
        return jListSuppliers;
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
        return m_jtxtName2;
    }

    public JEditorString getTxtName2() {
        return m_jtxtName2;
    }

    public JEditorKeys getEditorKeys() {
        return m_jKeys;
    }

    public JImageViewer getImageViewer() {
        return jImageViewerSupplier;
    }
}
