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

import com.openbravo.basic.AppLocal;
import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.MessageInf;
import com.openbravo.data.gui.modal.PosUIModal;
import com.openbravo.data.loader.TableDefinition;
import com.openbravo.data.user.DirtyManager;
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

/**
 * Programmatic Swing dialog panel for quick creation of a new supplier record.
 */
public class JNewSupplierPanel extends JPanel {

    @Serial
    private static final long serialVersionUID = 1L;

    private SupplierService dlSupplier;
    private TableDefinition<SupplierInfo> tsuppliers;
    private SupplierInfoExt selectedSupplier;
    private SuppliersView suppliersView;
    private PosUIModal modalContext;

    // UI Components
    private JPanel jFormPanel;
    private JButton m_jBtnCancel;
    private JButton m_jBtnOK;

    public JNewSupplierPanel() {
        initComponents();
        initDomainAdapters();
    }

    public JNewSupplierPanel(AppView app) {
        initComponents();
        init(app);
        initDomainAdapters();
    }

    private void initDomainAdapters() {
        setName("kriolos:suppliers:new-supplier-panel");
        jFormPanel.setName("kriolos:suppliers:new-supplier-form-container");
        m_jBtnOK.setName("kriolos:suppliers:btn-ok");
        m_jBtnCancel.setName("kriolos:suppliers:btn-cancel");
    }

    public void setModalContext(PosUIModal modalContext) {
        this.modalContext = modalContext;
    }

    public static SupplierInfoExt show(Component parent, AppView app) {
        var panel = new JNewSupplierPanel(app);
        PosUIModal modal = PosUIModal.create(parent, panel)
                .setTitle(AppLocal.getIntString("label.supplier"))
                .setModal(true)
                .setResizable(false);
        panel.setModalContext(modal);
        modal.show();
        return panel.getSelectedSupplier();
    }

    private void init(AppView app) {
        if (app == null) {
            return;
        }
        dlSupplier = app.getBean(SupplierService.class);
        tsuppliers = dlSupplier != null ? dlSupplier.getTableSuppliers() : null;

        DirtyManager dirty = new DirtyManager();
        suppliersView = new SuppliersView(app, dirty);
        suppliersView.writeValueInsert();
        jFormPanel.removeAll();
        jFormPanel.add(suppliersView, BorderLayout.CENTER);

        if (getRootPane() != null) {
            getRootPane().setDefaultButton(m_jBtnOK);
        }
    }

    public SupplierInfo createValue() throws BasicException {
        return suppliersView != null ? suppliersView.createValue() : null;
    }

    public SupplierInfoExt getSelectedSupplier() {
        return selectedSupplier;
    }

    private void initComponents() {
        setLayout(new BorderLayout());

        jFormPanel = new JPanel(new BorderLayout());
        jFormPanel.setFont(new Font("Arial", Font.PLAIN, 14));
        jFormPanel.setPreferredSize(new Dimension(660, 310));
        add(jFormPanel, BorderLayout.CENTER);

        var actionsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 5));

        m_jBtnCancel = new JButton();
        m_jBtnCancel.setFont(new Font("Arial", Font.PLAIN, 14));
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
        m_jBtnOK.setFont(new Font("Arial", Font.PLAIN, 14));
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
            SupplierInfo supplier = createValue();
            if (supplier == null || tsuppliers == null || dlSupplier == null) {
                return;
            }
            String m_oId = supplier.getId();

            int status = tsuppliers.getInsertSentence().exec(supplier);

            if (status > 0) {
                selectedSupplier = dlSupplier.loadSupplierExt(m_oId);
                if (modalContext != null) {
                    modalContext.setResult(selectedSupplier);
                    modalContext.close();
                }
            } else {
                MessageInf msg = new MessageInf(MessageInf.SGN_NOTICE,
                        AppLocal.getIntString("message.nosave"), "Error save");
                msg.show(this);
            }
        } catch (BasicException ex) {
            MessageInf msg = new MessageInf(MessageInf.SGN_NOTICE,
                    AppLocal.getIntString("message.nosave"), ex);
            msg.show(this);
        }
    }

    private void m_jBtnCancelActionPerformed(ActionEvent evt) {
        selectedSupplier = null;
        if (modalContext != null) {
            modalContext.close();
        }
    }

    // Component Getters & Test Hooks
    public JPanel getFormPanel() {
        return jFormPanel;
    }

    public JButton getBtnOK() {
        return m_jBtnOK;
    }

    public JButton getBtnCancel() {
        return m_jBtnCancel;
    }

    void setSupplierService(SupplierService dlSupplier) {
        this.dlSupplier = dlSupplier;
        this.tsuppliers = dlSupplier != null ? dlSupplier.getTableSuppliers() : null;
    }

    void setSuppliersView(SuppliersView suppliersView) {
        this.suppliersView = suppliersView;
    }
}
