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
import com.openbravo.beans.JFlowPanel;
import com.openbravo.data.gui.MessageInf;
import com.openbravo.format.Formats;
import com.openbravo.pos.container.BeanFactoryApp;
import com.openbravo.pos.container.BeanFactoryException;
import com.openbravo.pos.panels.AppView;
import com.openbravo.pos.panels.JPanelView;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * Programmatic Swing panel for employee check-in, check-out, and break tracking.
 */
public class JPanelEmployeePresence extends JPanel implements JPanelView, BeanFactoryApp {

    @Serial
    private static final long serialVersionUID = 1L;

    private AppView app;
    private ShiftService shiftService;
    private JFlowPanel jBreaks;

    // UI Components
    private JButton btnCheckIn;
    private JButton btnCheckOut;
    private JScrollPane jScrollPane1;
    private JLabel message;

    public JPanelEmployeePresence() {
        initComponents();
        initDomainAdapters();
        this.setVisible(true);
    }

    private void initDomainAdapters() {
        setName("kriolos:epm:presence-panel");
        message.setName("kriolos:epm:lbl-message");
        btnCheckIn.setName("kriolos:epm:btn-checkin");
        btnCheckOut.setName("kriolos:epm:btn-checkout");
        jScrollPane1.setName("kriolos:epm:scroll-breaks");
    }

    @Override
    public void init(AppView app) throws BeanFactoryException {
        this.app = app;
        shiftService = app.getBean(ShiftService.class);
    }

    @Deprecated
    public DataLogicPresenceManagement getDataLogicPresenceManagement() {
        return shiftService instanceof DataLogicPresenceManagement dl ? dl : null;
    }

    private void listBreaks() {
        try {
            jScrollPane1.getViewport().setView(null);
            jBreaks = new JFlowPanel();
            jBreaks.applyComponentOrientation(getComponentOrientation());
            List<Break> breaks = shiftService.listBreaksVisible();
            for (Break m_break : breaks) {
                var btn = new JButton(new BreakAction(m_break));
                btn.applyComponentOrientation(getComponentOrientation());
                btn.setFocusPainted(false);
                btn.setFocusable(false);
                btn.setRequestFocusEnabled(false);
                btn.setHorizontalAlignment(SwingConstants.LEADING);
                btn.setMaximumSize(new Dimension(190, 50));
                btn.setPreferredSize(new Dimension(190, 50));
                btn.setMinimumSize(new Dimension(190, 50));

                jBreaks.add(btn);
            }
            jScrollPane1.getViewport().setView(jBreaks);
        } catch (BasicException ee) {
            java.util.logging.Logger.getLogger(JPanelEmployeePresence.class.getName()).log(java.util.logging.Level.FINE, "Ignored exception", ee);
            // Ignored as in original implementation
        }
    }

    private class BreakAction extends AbstractAction {

        @Serial
        private static final long serialVersionUID = 1L;

        private final Break m_break;

        public BreakAction(Break aBreak) {
            m_break = aBreak;
            putValue(NAME, m_break.getName());
        }

        public Break getBreak() {
            return m_break;
        }

        @Override
        @SuppressWarnings("deprecation")
        public void actionPerformed(ActionEvent evt) {
            try {
                shiftService.startBreak(app.getAppUserView().getUser().getId(), m_break.getId());
                message.setText(app.getAppUserView().getUser().getName() + " "
                        + AppLocal.getIntString("message.leavefor") + " " + m_break.getName() + " "
                        + AppLocal.getIntString("message.at") + " " + Formats.TIMESTAMP.formatValue(new Date()));
                BreakAction();
            } catch (BasicException ex) {
                message.setText(AppLocal.getIntString("message.probleminbreak"));
            }
        }
    }

    @Override
    public String getTitle() {
        return AppLocal.getIntString("Menu.CheckInCheckOut");
    }

    @Override
    public void activate() throws BasicException {
        boolean isOnLeave = shiftService.isOnLeave(app.getAppUserView().getUser().getId());
        listBreaks();
        if (isOnLeave) {
            message.setText(app.getAppUserView().getUser().getName() + " " + AppLocal.getIntString("message.leavecontrol"));
            LeaveAction();
        } else {
            boolean isCheckedIn = shiftService.isCheckedIn(app.getAppUserView().getUser().getId());
            if (isCheckedIn) {
                Date lastCheckIn = shiftService.getLastCheckIn(app.getAppUserView().getUser().getId());
                message.setText(app.getAppUserView().getUser().getName() + " "
                        + AppLocal.getIntString("message.checkedin") + " " + Formats.TIMESTAMP.formatValue(lastCheckIn));
                CheckInAction();
            } else {
                Date lastCheckOut = shiftService.getLastCheckOut(app.getAppUserView().getUser().getId());
                if (lastCheckOut != null) {
                    message.setText(app.getAppUserView().getUser().getName() + " "
                            + AppLocal.getIntString("message.checkedout") + " " + Formats.TIMESTAMP.formatValue(lastCheckOut));
                } else {
                    message.setText(app.getAppUserView().getUser().getName() + " " + AppLocal.getIntString("message.noshift"));
                }
                CheckOutAction();
            }
            boolean isOnBreak = shiftService.isOnBreak(app.getAppUserView().getUser().getId());
            if (isOnBreak) {
                ShiftBreakActivity lastBreak = shiftService.getLastBreakActivity(app.getAppUserView().getUser().getId());
                message.setText(app.getAppUserView().getUser().getName() + " "
                        + AppLocal.getIntString("message.leavefor") + " " + lastBreak.breakName() + " "
                        + AppLocal.getIntString("message.at") + " " + Formats.TIMESTAMP.formatValue(lastBreak.startTime()));
                BreakAction();
            }
        }
    }

    @Override
    public boolean deactivate() {
        return true;
    }

    @Override
    public JComponent getComponent() {
        return this;
    }

    @Override
    public Object getBean() {
        return this;
    }

    private void CheckInAction() {
        btnCheckIn.setEnabled(false);
        btnCheckOut.setEnabled(true);
        if (jBreaks != null) {
            jBreaks.setEnabled(true);
        }
    }

    private void CheckOutAction() {
        btnCheckIn.setEnabled(true);
        btnCheckOut.setEnabled(false);
        if (jBreaks != null) {
            jBreaks.setEnabled(false);
        }
    }

    private void BreakAction() {
        btnCheckIn.setEnabled(true);
        btnCheckOut.setEnabled(true);
        if (jBreaks != null) {
            jBreaks.setEnabled(false);
        }
    }

    private void LeaveAction() {
        btnCheckIn.setEnabled(false);
        btnCheckOut.setEnabled(false);
        if (jBreaks != null) {
            jBreaks.setEnabled(false);
        }
    }

    private void initComponents() {
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        message = new JLabel();
        message.setFont(new Font("Arial", Font.PLAIN, 14));
        message.setHorizontalAlignment(SwingConstants.CENTER);
        message.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UIManager.getDefaults().getColor("Button.darkShadow")),
                BorderFactory.createEmptyBorder(1, 4, 1, 4)));
        message.setOpaque(true);
        message.setPreferredSize(new Dimension(160, 50));
        message.setRequestFocusEnabled(false);
        add(message, BorderLayout.NORTH);

        var centerPanel = new JPanel(new BorderLayout(12, 18));

        var buttonsPanel = new JPanel(new GridLayout(1, 2, 12, 0));
        btnCheckIn = new JButton("Check In");
        btnCheckIn.setFont(new Font("Arial", Font.PLAIN, 12));
        btnCheckIn.setPreferredSize(new Dimension(256, 49));
        btnCheckIn.addActionListener(e -> btnCheckInActionPerformed());
        buttonsPanel.add(btnCheckIn);

        btnCheckOut = new JButton("Check Out");
        btnCheckOut.setFont(new Font("Arial", Font.PLAIN, 12));
        btnCheckOut.setPreferredSize(new Dimension(248, 49));
        btnCheckOut.addActionListener(e -> btnCheckOutActionPerformed());
        buttonsPanel.add(btnCheckOut);

        centerPanel.add(buttonsPanel, BorderLayout.NORTH);

        jScrollPane1 = new JScrollPane();
        jScrollPane1.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        jScrollPane1.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        jScrollPane1.setFont(new Font("Arial", Font.PLAIN, 12));
        jScrollPane1.setPreferredSize(new Dimension(570, 120));
        centerPanel.add(jScrollPane1, BorderLayout.CENTER);

        add(centerPanel, BorderLayout.CENTER);
    }

    private void btnCheckInActionPerformed() {
        try {
            boolean isOnBreak = shiftService.isOnBreak(app.getAppUserView().getUser().getId());
            if (isOnBreak) {
                shiftService.endBreak(app.getAppUserView().getUser().getId());
                message.setText(app.getAppUserView().getUser().getName()
                        + AppLocal.getIntString("message.breakoverandcheckedin") + " " + Formats.TIMESTAMP.formatValue(new Date()));
            } else {
                shiftService.checkIn(app.getAppUserView().getUser().getId());
                message.setText(app.getAppUserView().getUser().getName() + " "
                        + AppLocal.getIntString("message.checkedin") + " " + Formats.TIMESTAMP.formatValue(new Date()));
            }
        } catch (BasicException ex) {
            var msg = new MessageInf(MessageInf.SGN_WARNING, AppLocal.getIntString("message.cannotcheckin"));
            msg.show(this);
        }
        CheckInAction();
    }

    private void btnCheckOutActionPerformed() {
        try {
            boolean isOnBreak = shiftService.isOnBreak(app.getAppUserView().getUser().getId());
            if (isOnBreak) {
                shiftService.endBreak(app.getAppUserView().getUser().getId());
                message.setText(app.getAppUserView().getUser().getName() + " "
                        + AppLocal.getIntString("message.breakoverandcheckedout") + " " + Formats.TIMESTAMP.formatValue(new Date()));
            } else {
                message.setText(app.getAppUserView().getUser().getName() + " "
                        + AppLocal.getIntString("message.checkedout") + " " + Formats.TIMESTAMP.formatValue(new Date()));
            }
            shiftService.checkOut(app.getAppUserView().getUser().getId());
        } catch (BasicException ex) {
            var msg = new MessageInf(MessageInf.SGN_WARNING, AppLocal.getIntString("message.cannotcheckout"));
            msg.show(this);
        }
        CheckOutAction();
    }

    // Component Getters for Automation & Testing
    public JButton getBtnCheckIn() {
        return btnCheckIn;
    }

    public JButton getBtnCheckOut() {
        return btnCheckOut;
    }

    public JLabel getMessageLabel() {
        return message;
    }

    public JScrollPane getScrollBreaks() {
        return jScrollPane1;
    }
}
