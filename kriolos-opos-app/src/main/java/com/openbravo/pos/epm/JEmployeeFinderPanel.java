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

package com.openbravo.pos.epm;

import com.openbravo.basic.AppLocal;
import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.modal.PosUIModal;
import com.openbravo.data.loader.QBFCompareEnum;
import com.openbravo.data.user.EditorCreator;
import com.openbravo.data.user.ListProvider;
import com.openbravo.editor.JEditorKeys;
import com.openbravo.editor.JEditorString;

import javax.swing.AbstractListModel;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.event.ListSelectionEvent;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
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
 * Programmatic Swing dialog panel for searching and selecting {@link EmployeeInfo} records.
 */
public class JEmployeeFinderPanel extends JPanel implements EditorCreator<Object> {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final Logger LOGGER = Logger.getLogger(JEmployeeFinderPanel.class.getName());

    private EmployeeInfoExt selectedEmployee;
    private ListProvider<EmployeeInfoExt> lpr;
    private PosUIModal modalContext;

    // UI Components
    private JLabel jLabel5;
    private JEditorString m_jtxtName;
    private JButton jbtnReset;
    private JButton jbtnExecute;
    private JList<EmployeeInfoExt> jListEmployees;
    private JScrollPane jScrollPane1;
    private JEditorKeys m_jKeys;
    private JButton jcmdCancel;
    private JButton jcmdOK;

    public JEmployeeFinderPanel() {
        initComponents();
        initDomainAdapters();
    }

    public JEmployeeFinderPanel(ShiftService shiftService) {
        initComponents();
        init(shiftService);
        initDomainAdapters();
    }

    @Deprecated
    public JEmployeeFinderPanel(DataLogicPresenceManagement dlPresenceManagement) {
        this((ShiftService) dlPresenceManagement);
    }

    private void initDomainAdapters() {
        setName("kriolos:epm:employee-finder-panel");
        jbtnExecute.setName("kriolos:epm:btn-execute");
        jbtnReset.setName("kriolos:epm:btn-reset");
        jcmdOK.setName("kriolos:epm:btn-ok");
        jcmdCancel.setName("kriolos:epm:btn-cancel");
        jListEmployees.setName("kriolos:epm:list-employees");
        m_jtxtName.setName("kriolos:epm:input-name");
        m_jKeys.setName("kriolos:epm:keys");
    }

    public void setModalContext(PosUIModal modalContext) {
        this.modalContext = modalContext;
    }

    public static EmployeeInfo show(Component parent, ShiftService shiftService) {
        return show(parent, shiftService, null);
    }

    public static EmployeeInfo show(Component parent, ShiftService shiftService, EmployeeInfo initialEmployee) {
        var panel = new JEmployeeFinderPanel(shiftService);
        if (initialEmployee != null) {
            panel.search(initialEmployee);
        }
        PosUIModal modal = PosUIModal.create(parent, panel)
                .setTitle(AppLocal.getIntString("form.customertitle"))
                .setModal(true)
                .setResizable(true);
        panel.setModalContext(modal);
        modal.show();
        return panel.getSelectedEmployee();
    }

    @Deprecated
    public static EmployeeInfo show(Component parent, DataLogicPresenceManagement dlPresenceManagement) {
        return show(parent, (ShiftService) dlPresenceManagement);
    }

    @Deprecated
    public static EmployeeInfo show(Component parent, DataLogicPresenceManagement dlPresenceManagement, EmployeeInfo initialEmployee) {
        return show(parent, (ShiftService) dlPresenceManagement, initialEmployee);
    }

    public EmployeeInfoExt getSelectedEmployee() {
        return selectedEmployee;
    }

    public void init(ShiftService shiftService) {
        jScrollPane1.getVerticalScrollBar().setPreferredSize(new Dimension(35, 35));
        m_jtxtName.addEditorKeys(m_jKeys);
        m_jtxtName.reset();
        lpr = shiftService != null ? shiftService.getEmployeeListProvider(this) : null;
        jListEmployees.setCellRenderer(new EmployeeRenderer());

        if (getRootPane() != null) {
            getRootPane().setDefaultButton(jcmdOK);
        }

        selectedEmployee = null;
    }

    public void search(EmployeeInfo employee) {
        if (employee == null || employee.getName() == null || employee.getName().isEmpty()) {
            m_jtxtName.reset();
            cleanSearch();
        } else {
            m_jtxtName.setText(employee.getName());
            executeSearch();
        }
    }

    public void cleanSearch() {
        jListEmployees.setModel(new EmployeeListModel(new ArrayList<>()));
        selectedEmployee = null;
        jcmdOK.setEnabled(false);
    }

    public void executeSearch() {
        if (lpr == null) {
            return;
        }

        try {
            List<EmployeeInfoExt> data = lpr.loadData();
            jListEmployees.setModel(new EmployeeListModel(data != null ? data : new ArrayList<>()));
            if (jListEmployees.getModel().getSize() > 0) {
                jListEmployees.setSelectedIndex(0);
                selectedEmployee = jListEmployees.getSelectedValue();
                jcmdOK.setEnabled(true);
            } else {
                selectedEmployee = null;
                jcmdOK.setEnabled(false);
            }
        } catch (BasicException e) {
            LOGGER.log(Level.WARNING, "Exception executing employee search", e);
        }
    }

    @Override
    public Object createValue() throws BasicException {
        Object[] afilter = new Object[2];
        if (m_jtxtName.getText() == null || m_jtxtName.getText().isEmpty()) {
            afilter[0] = QBFCompareEnum.COMP_NONE;
            afilter[1] = null;
        } else {
            afilter[0] = QBFCompareEnum.COMP_RE;
            afilter[1] = "%" + m_jtxtName.getText() + "%";
        }
        return afilter;
    }

    private static class EmployeeListModel extends AbstractListModel<EmployeeInfoExt> {

        @Serial
        private static final long serialVersionUID = 1L;

        private final List<EmployeeInfoExt> m_data;

        public EmployeeListModel(List<EmployeeInfoExt> data) {
            m_data = data != null ? data : new ArrayList<>();
        }

        @Override
        public EmployeeInfoExt getElementAt(int index) {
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

        // Search Filter Input Row
        var filterInputPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        jLabel5 = new JLabel(AppLocal.getIntString("label.name"));
        jLabel5.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel5.setPreferredSize(new Dimension(90, 25));
        filterInputPanel.add(jLabel5);

        m_jtxtName = new JEditorString();
        m_jtxtName.setFont(new Font("Arial", Font.PLAIN, 14));
        m_jtxtName.setPreferredSize(new Dimension(221, 25));
        filterInputPanel.add(m_jtxtName);

        centerContainer.add(filterInputPanel, BorderLayout.PAGE_START);

        // Results Section: Action Buttons at Top, JList in Center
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

        jListEmployees = new JList<>();
        jListEmployees.setFont(new Font("Arial", Font.PLAIN, 14));
        jListEmployees.setFocusable(false);
        jListEmployees.setRequestFocusEnabled(false);
        jListEmployees.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent evt) {
                jListEmployeesMouseClicked(evt);
            }
        });
        jListEmployees.addListSelectionListener(this::jListEmployeesValueChanged);

        jScrollPane1 = new JScrollPane(jListEmployees);
        jScrollPane1.setPreferredSize(new Dimension(400, 147));
        resultsPanel.add(jScrollPane1, BorderLayout.CENTER);

        centerContainer.add(resultsPanel, BorderLayout.CENTER);
        add(centerContainer, BorderLayout.CENTER);

        // East Area: Keypad on North, Cancel/OK buttons on South
        var eastContainer = new JPanel(new BorderLayout());

        m_jKeys = new JEditorKeys();
        eastContainer.add(m_jKeys, BorderLayout.NORTH);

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
        selectedEmployee = jListEmployees.getSelectedValue();
        if (modalContext != null) {
            modalContext.setResult(selectedEmployee);
            modalContext.close();
        }
    }

    private void jcmdCancelActionPerformed(ActionEvent evt) {
        selectedEmployee = null;
        if (modalContext != null) {
            modalContext.close();
        }
    }

    private void jbtnExecuteActionPerformed(ActionEvent evt) {
        executeSearch();
    }

    private void jListEmployeesValueChanged(ListSelectionEvent evt) {
        selectedEmployee = jListEmployees.getSelectedValue();
        jcmdOK.setEnabled(selectedEmployee != null);
    }

    private void jListEmployeesMouseClicked(MouseEvent evt) {
        if (evt.getClickCount() == 2 && jListEmployees.getSelectedValue() != null) {
            selectedEmployee = jListEmployees.getSelectedValue();
            if (modalContext != null) {
                modalContext.setResult(selectedEmployee);
                modalContext.close();
            }
        }
    }

    private void jbtnResetActionPerformed(ActionEvent evt) {
        m_jtxtName.reset();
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

    public JList<EmployeeInfoExt> getEmployeeList() {
        return jListEmployees;
    }

    public JEditorString getTxtName() {
        return m_jtxtName;
    }

    public JEditorKeys getEditorKeys() {
        return m_jKeys;
    }

    public ListProvider<EmployeeInfoExt> getListProvider() {
        return lpr;
    }

    public void setListProvider(ListProvider<EmployeeInfoExt> lpr) {
        this.lpr = lpr;
    }
}
