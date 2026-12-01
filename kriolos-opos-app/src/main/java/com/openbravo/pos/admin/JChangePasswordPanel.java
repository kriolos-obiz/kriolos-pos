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

package com.openbravo.pos.admin;

import com.openbravo.basic.AppLocal;
import com.openbravo.data.gui.JMessagePanel;
import com.openbravo.data.gui.MessageInf;
import com.openbravo.data.gui.modal.PosUIModal;
import com.openbravo.util.Hashcypher;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.Serial;

/**
 * Panel-First modal for changing user passwords, managed via {@link PosUIModal}.
 */
public class JChangePasswordPanel extends JPanel {

    @Serial
    private static final long serialVersionUID = 1L;

    private String m_sOldPassword;
    private String m_sNewPassword;
    private PosUIModal modalContext;

    // UI Components
    private JLabel jLabel1;
    private JLabel jLabel2;
    private JLabel jLabel3;
    private JPasswordField jtxtPasswordOld;
    private JPasswordField jtxtPasswordNew;
    private JPasswordField jtxtPasswordRepeat;
    private JButton jcmdCancel;
    private JButton jcmdOK;

    public JChangePasswordPanel() {
        initComponents();
        initDomainAdapters();
    }

    private void initDomainAdapters() {
        setName("kriolos:admin:change-password-panel");
        jtxtPasswordOld.setName("kriolos:admin:txt-password-old");
        jtxtPasswordNew.setName("kriolos:admin:txt-password-new");
        jtxtPasswordRepeat.setName("kriolos:admin:txt-password-repeat");
        jcmdOK.setName("kriolos:admin:btn-ok");
        jcmdCancel.setName("kriolos:admin:btn-cancel");
    }

    public void setModalContext(PosUIModal modalContext) {
        this.modalContext = modalContext;
    }

    public void init(String sOldPassword) {
        m_sOldPassword = sOldPassword;
        m_sNewPassword = null;
    }

    public String getNewPassword() {
        return m_sNewPassword;
    }

    /**
     * Static launcher presenting the change password panel via {@link PosUIModal}.
     *
     * @param parent       Calling parent component.
     * @param sOldPassword Current hashed password to authenticate against.
     * @return New hashed password, or null if canceled.
     */
    public static String showMessage(Component parent, String sOldPassword) {
        var panel = new JChangePasswordPanel();
        panel.init(sOldPassword);

        PosUIModal modal = PosUIModal.create(parent, panel)
                .setTitle(AppLocal.getIntString("title.changepassword"))
                .setModal(true)
                .setResizable(false);

        panel.setModalContext(modal);
        modal.show();

        return panel.getNewPassword();
    }

    private void onCancel() {
        m_sNewPassword = null;
        if (modalContext != null) {
            modalContext.close();
        }
    }

    private void onOK() {
        String p1 = new String(jtxtPasswordNew.getPassword());
        String p2 = new String(jtxtPasswordRepeat.getPassword());

        if (p1.equals(p2)) {
            if (Hashcypher.authenticate(new String(jtxtPasswordOld.getPassword()), m_sOldPassword)) {
                m_sNewPassword = Hashcypher.hashString(p1);
                if (modalContext != null) {
                    modalContext.setResult(m_sNewPassword);
                    modalContext.close();
                }
            } else {
                JMessagePanel.showMessage(this, new MessageInf(MessageInf.SGN_WARNING, AppLocal.getIntString("message.BadPassword")));
            }
        } else {
            JMessagePanel.showMessage(this, new MessageInf(MessageInf.SGN_WARNING, AppLocal.getIntString("message.changepassworddistinct")));
        }
    }

    private void initComponents() {
        setLayout(new BorderLayout());

        var formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        var gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        Font labelFont = new Font("Arial", Font.PLAIN, 14);
        Font fieldFont = new Font("Arial", Font.PLAIN, 14);

        // Row 0: Old Password
        jLabel1 = new JLabel(AppLocal.getIntString("label.passwordold"));
        jLabel1.setFont(labelFont);
        jLabel1.setPreferredSize(new Dimension(150, 30));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0.0;
        formPanel.add(jLabel1, gbc);

        jtxtPasswordOld = new JPasswordField();
        jtxtPasswordOld.setFont(fieldFont);
        jtxtPasswordOld.setPreferredSize(new Dimension(180, 30));
        gbc.gridx = 1;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        formPanel.add(jtxtPasswordOld, gbc);

        // Row 1: New Password
        jLabel2 = new JLabel(AppLocal.getIntString("label.passwordnew"));
        jLabel2.setFont(labelFont);
        jLabel2.setPreferredSize(new Dimension(150, 30));
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0.0;
        formPanel.add(jLabel2, gbc);

        jtxtPasswordNew = new JPasswordField();
        jtxtPasswordNew.setFont(new Font("Arial", Font.PLAIN, 12));
        jtxtPasswordNew.setPreferredSize(new Dimension(180, 30));
        gbc.gridx = 1;
        gbc.gridy = 1;
        gbc.weightx = 1.0;
        formPanel.add(jtxtPasswordNew, gbc);

        // Row 2: Repeat Password
        jLabel3 = new JLabel(AppLocal.getIntString("label.passwordrepeat"));
        jLabel3.setFont(labelFont);
        jLabel3.setPreferredSize(new Dimension(150, 30));
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.weightx = 0.0;
        formPanel.add(jLabel3, gbc);

        jtxtPasswordRepeat = new JPasswordField();
        jtxtPasswordRepeat.setFont(fieldFont);
        jtxtPasswordRepeat.setPreferredSize(new Dimension(180, 30));
        gbc.gridx = 1;
        gbc.gridy = 2;
        gbc.weightx = 1.0;
        formPanel.add(jtxtPasswordRepeat, gbc);

        add(formPanel, BorderLayout.CENTER);

        // South Area: Action Buttons
        var actionsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 5));

        jcmdCancel = new JButton();
        jcmdCancel.setFont(new Font("Arial", Font.PLAIN, 12));
        var cancelIcon = getClass().getResource("/com/openbravo/images/cancel.png");
        if (cancelIcon != null) {
            jcmdCancel.setIcon(new ImageIcon(cancelIcon));
        }
        jcmdCancel.setText(AppLocal.getIntString("button.cancel"));
        jcmdCancel.setPreferredSize(new Dimension(110, 45));
        jcmdCancel.addActionListener(e -> onCancel());
        actionsPanel.add(jcmdCancel);

        jcmdOK = new JButton();
        jcmdOK.setFont(new Font("Arial", Font.PLAIN, 12));
        var okIcon = getClass().getResource("/com/openbravo/images/ok.png");
        if (okIcon != null) {
            jcmdOK.setIcon(new ImageIcon(okIcon));
        }
        jcmdOK.setText(AppLocal.getIntString("button.ok"));
        jcmdOK.setPreferredSize(new Dimension(110, 45));
        jcmdOK.addActionListener(e -> onOK());
        actionsPanel.add(jcmdOK);

        add(actionsPanel, BorderLayout.SOUTH);
    }

    // Component Getters for Automation & Testing
    public JPasswordField getTxtPasswordOld() {
        return jtxtPasswordOld;
    }

    public JPasswordField getTxtPasswordNew() {
        return jtxtPasswordNew;
    }

    public JPasswordField getTxtPasswordRepeat() {
        return jtxtPasswordRepeat;
    }

    public JButton getBtnOK() {
        return jcmdOK;
    }

    public JButton getBtnCancel() {
        return jcmdCancel;
    }
}
