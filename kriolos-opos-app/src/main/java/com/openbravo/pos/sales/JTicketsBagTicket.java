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
package com.openbravo.pos.sales;

import com.openbravo.pos.customers.CustomerService;
import com.openbravo.pos.customers.DataLogicCustomers;
import com.openbravo.pos.panels.JTicketsFinder;
import com.openbravo.pos.ticket.FindTicketsInfo;
import java.awt.*;
import java.util.ArrayList;
import javax.swing.*;
import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.JMessagePanel;
import com.openbravo.data.gui.MessageInf;
import com.openbravo.pos.cash.CashManagementService;
import com.openbravo.pos.cash.CashManagementServiceImpl;
import com.openbravo.basic.AppLocal;
import com.openbravo.pos.panels.AppView;
import com.openbravo.pos.admin.DataLogicSystem;
import com.openbravo.pos.resources.ResourceService;
import com.openbravo.pos.hardware.PosHardwareManager;
import com.openbravo.pos.spi.hardware.printer.DevicePrinter;
import com.openbravo.pos.spi.hardware.DeviceTicket;
import com.openbravo.pos.ticket.TicketParser;
import com.openbravo.pos.spi.hardware.printer.TicketPrinterException;
import com.openbravo.pos.spi.hardware.printer.VirtualPrinter;
import com.openbravo.pos.scripting.ScriptEngine;
import com.openbravo.pos.scripting.ScriptException;
import com.openbravo.pos.scripting.ScriptFactory;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.pos.ticket.immutable.TicketSnapshot;
import com.openbravo.pos.ticket.immutable.TicketSnapshotFactory;
import com.openbravo.pos.ticket.TicketLineInfo;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 *
 * @author JG uniCenta
 */
@SuppressWarnings({"deprecation", "rawtypes", "unchecked"})
public class JTicketsBagTicket extends JTicketsBag {
    private static final long serialVersionUID = 1L;

    private static final Logger LOGGER = Logger.getLogger(JTicketsBagTicket.class.getName());
    private ResourceService resourceService = null;
    @Deprecated
    private DataLogicSystem m_dlSystem = null;
    private CustomerService customerService = null;
    @Deprecated
    protected DataLogicCustomers dlCustomers = null;
    private final TicketLifecycleService ticketLifecycleService;
    private final TaxService taxService;

    private SalesService salesService;
    // private TaxesLogic taxeslogic;

    private final DeviceTicket previewDeviceTicket;
    private final TicketParser previewTicketParser;
    private final TicketParser systemTicketParser;

    private TicketInfo m_ticket;
    private TicketInfo m_ticketCopy;

    private final JTicketsBagTicketBag m_TicketsBagTicketBag;
    private final JPanelTicketEdits m_panelticketedit;

    private final AppView m_App;
    
    private CashManagementService cashManagementService;

    /**
     * Creates new form JTicketsBagTicket
     *
     * @param app
     * @param panelticket
     */
    public JTicketsBagTicket(AppView app, JPanelTicketEdits panelticket) {

        super(app, panelticket);
        m_App = app;

        m_panelticketedit = panelticket;
        resourceService = m_App.getBean(ResourceService.class);
        m_dlSystem = (resourceService instanceof DataLogicSystem) ? (DataLogicSystem) resourceService : null;
        ticketLifecycleService = m_App.getBean(TicketLifecycleService.class);
        taxService = m_App.getBean(TaxService.class);
        customerService = m_App.getBean(CustomerService.class);
        dlCustomers = (customerService instanceof DataLogicCustomers) ? (DataLogicCustomers) customerService : m_App.getBean(DataLogicCustomers.class);

        previewDeviceTicket = PosHardwareManager.createPreviewTicketDevice();

        previewTicketParser = m_App.createTicketParser(previewDeviceTicket);
        systemTicketParser = m_App.createTicketParser();

        initComponents();

        m_TicketsBagTicketBag = new JTicketsBagTicketBag(this);

        m_jTicketEditor.addEditorKeys(m_jKeys);

        DevicePrinter previewPrinter = previewDeviceTicket.getDevicePrinter("1");
        if (previewPrinter instanceof VirtualPrinter virtualPrinter) {
            JComponent comp = virtualPrinter.getComponent(JComponent.class);
            if (comp != null) {
                m_jPanelTicket.add(comp, BorderLayout.CENTER);
            }
        }

        salesService = new SalesServiceImpl(new TaxesLogic(taxService.getTaxListAll()));
        
        cashManagementService = new CashManagementServiceImpl(m_App.getSession());
    }

    /**
     *
     */
    @Override
    public void activate() {

        m_ticket = null;
        m_ticketCopy = null;

        printTicket();

        m_jTicketEditor.reset();
        m_jTicketEditor.activate();

        m_panelticketedit.setActiveTicket(null, null);

        jrbSales.setSelected(true);

        m_jEdit.setVisible(m_App.hasPermission("sales.EditTicket"));
        m_jRefund.setVisible(m_App.hasPermission("sales.RefundTicket"));
        m_jPrint.setVisible(m_App.hasPermission("sales.PrintTicket"));

    }

    /**
     *
     * @return
     */
    @Override
    public boolean deactivate() {

        m_ticket = null;
        m_ticketCopy = null;
        return true;

    }

    /**
     *
     */
    @Override
    public void deleteTicket() {

        if (m_ticketCopy != null) {
            // Para editar borramos el ticket anterior
            try {
                ticketLifecycleService.deleteTicket(DeleteTicketCommand.of(m_ticketCopy, m_App.getInventoryLocation()));
            } catch (BasicException eData) {
                LOGGER.log(Level.WARNING, null, eData);
                MessageInf msg = new MessageInf(MessageInf.SGN_NOTICE, AppLocal.getIntString("message.nosaveticket"),
                        eData);
                msg.show(this);
            }
        }

        m_ticket = null;
        m_ticketCopy = null;
        resetToTicket();
    }

    /**
     *
     */
    public void canceleditionTicket() {

        m_ticketCopy = null;
        resetToTicket();
    }

    private void resetToTicket() {
        printTicket();
        m_jTicketEditor.reset();
        m_jTicketEditor.activate();
        m_panelticketedit.setActiveTicket(null, null);
    }

    /**
     *
     * @return
     */
    @Override
    protected JComponent getBagComponent() {
        return m_TicketsBagTicketBag;
    }

    /**
     *
     * @return
     */
    @Override
    protected JComponent getNullComponent() {
        return this;
    }

    /**
     * Read ticket
     *
     * iTicketid (MUST be Integer to allow null)
     *
     * @param iTicketid
     * @param iTickettype Type of ticket (0 => Sales, 1=> Refound)
     */
    private void readTicket(Integer iTicketid, int iTickettype) {

        try {

            TicketInfo ticket = (iTicketid != null)
                    ? ticketLifecycleService.loadTicket(iTickettype, iTicketid)
                    : null;

            if (ticket == null) {
                JFrame frame = new JFrame();
                JOptionPane.showMessageDialog(frame,
                        AppLocal.getIntString("message.notexiststicket"),
                        AppLocal.getIntString("message.notexiststickettitle"),
                        JOptionPane.WARNING_MESSAGE);

            } else {
                m_ticket = ticket;
                m_ticketCopy = null;
                if (m_ticket.getTicketStatus() > 0) {
                    // if(m_ticket.getTicketType()== 1 || m_ticket.getTicketStatus()> 0) {
                    JFrame frame = new JFrame();
                    JOptionPane.showMessageDialog(frame,
                            AppLocal.getIntString("message.ticketrefunded"),
                            AppLocal.getIntString("message.ticketrefundedtitle"),
                            JOptionPane.WARNING_MESSAGE);
                    m_jEdit.setEnabled(false);
                    m_jRefund.setEnabled(false);
                } else {
                    if (m_ticket.getTicketStatus() > 0) {
                        m_jEdit.setEnabled(false);
                        m_jRefund.setEnabled(false);
                    } else {
                        m_jEdit.setEnabled(true);
                        m_jRefund.setEnabled(true);

                    }
                }
                try {
                    salesService.calculateTaxes(m_ticket);
                    // TicketTaxInfo[] taxlist = m_ticket.getTaxLines();
                } catch (TaxesException ex) {
                    LOGGER.log(Level.WARNING, "Exception calculate taxes", ex);
                }

                printTicket();
            }

        } catch (BasicException e) {

            LOGGER.log(Level.WARNING, null, e);
            MessageInf msg = new MessageInf(MessageInf.SGN_WARNING, AppLocal.getIntString("message.cannotloadticket"),
                    e);
            msg.show(this);
        }

        m_jTicketEditor.reset();
        m_jTicketEditor.activate();
    }

    private void printTicket() {

        

        try {
            if(m_ticket != null){
                boolean activeCAsh = cashManagementService.isCashActive(m_ticket.getActiveCash());
                boolean ticketAllow = m_ticket.getTicketType() == TicketInfo.RECEIPT_NORMAL && m_ticket.getTicketStatus() == 0;
            
                m_jEdit.setEnabled(ticketAllow && activeCAsh);
            }
        } catch (BasicException e) {

            LOGGER.log(Level.WARNING, "Exception on enable edit button", e);
            m_jEdit.setEnabled(false);
            m_jRefund.setEnabled(false);
        }

        if (m_ticket != null
                && m_ticket.getTicketType() == TicketInfo.RECEIPT_NORMAL
                && m_ticket.getTicketStatus() == 0) {
            m_jRefund.setEnabled(true);
        }

        m_jPrint.setEnabled(m_ticket != null);

        previewDeviceTicket.getDevicePrinter("1").reset();

        if (m_ticket == null) {
            m_jTicketId.setText(null);
        } else {
            m_jTicketId.setText(m_ticket.getName());

            printTicket(true);
        }
    }

    private void printTicket(boolean preview) {
        if (m_ticket != null) {

            TicketSnapshot ticketSnapshot = TicketSnapshotFactory.fromTicket(m_ticket);
            if (preview) {
                try {
                    ScriptEngine script = ScriptFactory.getScriptEngine(ScriptFactory.VELOCITY);
                    script.put("ticket", m_ticket);
                    script.put("ticketSnapshot", ticketSnapshot);
                    script.put("taxes", ticketSnapshot.taxes());
                    previewTicketParser
                            .printTicket(script.eval(resourceService.getResourceAsXML("Printer.TicketPreview")).toString());
                } catch (ScriptException | TicketPrinterException e) {
                    LOGGER.log(Level.WARNING, null, e);
                    MessageInf msg = new MessageInf(MessageInf.SGN_WARNING,
                            AppLocal.getIntString("message.cannotprintticket"), e);
                    msg.show(this);
                }
            } else {
                try {
                    ScriptEngine script = ScriptFactory.getScriptEngine(ScriptFactory.VELOCITY);
                    script.put("ticket", m_ticket);
                    script.put("ticketSnapshot", ticketSnapshot);
                    script.put("taxes", ticketSnapshot.taxes());
                    systemTicketParser
                            .printTicket(script.eval(resourceService.getResourceAsXML("Printer.TicketPreview")).toString());
                } catch (ScriptException | TicketPrinterException e) {
                    LOGGER.log(Level.WARNING, null, e);
                    JMessagePanel.showMessage(this, new MessageInf(MessageInf.SGN_NOTICE,
                            AppLocal.getIntString("message.cannotprintticket"), e));
                }
            }
        }
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    private void initComponents() {
        setName("kriolos:sales:tickets-bag-ticket");
        GridBagConstraints gridBagConstraints;

        buttonGroup1 = new ButtonGroup();
        m_jOptions = new JPanel();
        m_jButtons = new JPanel();
        m_jTicketId = new JLabel();
        jButton2 = new JButton();
        m_jEdit = new JButton();
        m_jRefund = new JButton();
        m_jPrint = new JButton();
        jPanel2 = new JPanel();
        m_jPanelTicket = new JPanel();
        jPanel3 = new JPanel();
        jPanel4 = new JPanel();
        m_jKeys = new com.openbravo.editor.JEditorKeys();
        jPanel5 = new JPanel();
        jButton1 = new JButton();
        m_jTicketEditor = new com.openbravo.editor.JEditorIntegerPositive();
        jPanel1 = new JPanel();
        jrbSales = new JRadioButton();
        jrbRefunds = new JRadioButton();

        setLayout(new BorderLayout());

        m_jTicketId.setFont(new Font("Arial", 0, 14)); // NOI18N
        m_jTicketId.setHorizontalAlignment(SwingConstants.CENTER);
        m_jTicketId.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory
                        .createLineBorder(UIManager.getDefaults().getColor("Button.darkShadow")),
                BorderFactory.createEmptyBorder(1, 4, 1, 4)));
        m_jTicketId.setOpaque(true);
        m_jTicketId.setPreferredSize(new Dimension(200, 30));
        m_jTicketId.setRequestFocusEnabled(false);

        jButton2.setFont(new Font("Arial", 0, 11)); // NOI18N
        jButton2.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/search24.png"))); // NOI18N
        jButton2.setToolTipText(AppLocal.getIntString("tooltip.ticketsearch")); // NOI18N
        jButton2.setFocusPainted(false);
        jButton2.setFocusable(false);
        jButton2.setMargin(new Insets(0, 4, 0, 4));
        jButton2.setMaximumSize(new Dimension(50, 40));
        jButton2.setMinimumSize(new Dimension(50, 40));
        jButton2.setPreferredSize(new Dimension(80, 45));
        jButton2.setRequestFocusEnabled(false);
        jButton2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton2ActionPerformed();
            }
        });

        m_jEdit.setFont(new Font("Arial", 0, 11)); // NOI18N
        m_jEdit.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/sale_editline.png"))); // NOI18N
        m_jEdit.setToolTipText(AppLocal.getIntString("tooltip.ticketedit")); // NOI18N
        m_jEdit.setFocusPainted(false);
        m_jEdit.setFocusable(false);
        m_jEdit.setMargin(new Insets(0, 4, 0, 4));
        m_jEdit.setMaximumSize(new Dimension(50, 40));
        m_jEdit.setMinimumSize(new Dimension(50, 40));
        m_jEdit.setPreferredSize(new Dimension(80, 45));
        m_jEdit.setRequestFocusEnabled(false);
        m_jEdit.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                m_jEditActionPerformed();
            }
        });

        m_jRefund.setFont(new Font("Arial", 0, 11)); // NOI18N
        m_jRefund.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/inbox.png"))); // NOI18N
        m_jRefund.setToolTipText(AppLocal.getIntString("tooltip.ticketrefund")); // NOI18N
        m_jRefund.setFocusPainted(false);
        m_jRefund.setFocusable(false);
        m_jRefund.setMargin(new Insets(0, 4, 0, 4));
        m_jRefund.setMaximumSize(new Dimension(50, 40));
        m_jRefund.setMinimumSize(new Dimension(50, 40));
        m_jRefund.setPreferredSize(new Dimension(80, 45));
        m_jRefund.setRequestFocusEnabled(false);
        m_jRefund.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                m_jRefundActionPerformed();
            }
        });

        m_jPrint.setFont(new Font("Arial", 0, 11)); // NOI18N
        m_jPrint.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/printer24.png"))); // NOI18N
        m_jPrint.setToolTipText(AppLocal.getIntString("tooltip.ticketreprint")); // NOI18N
        m_jPrint.setFocusPainted(false);
        m_jPrint.setFocusable(false);
        m_jPrint.setMargin(new Insets(0, 4, 0, 4));
        m_jPrint.setMaximumSize(new Dimension(50, 40));
        m_jPrint.setMinimumSize(new Dimension(50, 40));
        m_jPrint.setPreferredSize(new Dimension(80, 45));
        m_jPrint.setRequestFocusEnabled(false);
        m_jPrint.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                m_jPrintActionPerformed();
            }
        });

        GroupLayout m_jButtonsLayout = new GroupLayout(m_jButtons);
        m_jButtons.setLayout(m_jButtonsLayout);
        m_jButtonsLayout.setHorizontalGroup(
                m_jButtonsLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(m_jButtonsLayout.createSequentialGroup()
                                .addContainerGap()
                                .addComponent(m_jTicketId, GroupLayout.PREFERRED_SIZE,
                                        GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED, 12,
                                        Short.MAX_VALUE)
                                .addComponent(jButton2, GroupLayout.PREFERRED_SIZE,
                                        GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addGap(5, 5, 5)
                                .addComponent(m_jEdit, GroupLayout.PREFERRED_SIZE,
                                        GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addGap(5, 5, 5)
                                .addComponent(m_jRefund, GroupLayout.PREFERRED_SIZE,
                                        GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addGap(5, 5, 5)
                                .addComponent(m_jPrint, GroupLayout.PREFERRED_SIZE,
                                        GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)));
        m_jButtonsLayout.setVerticalGroup(
                m_jButtonsLayout.createParallelGroup(GroupLayout.Alignment.TRAILING)
                        .addGroup(m_jButtonsLayout.createSequentialGroup()
                                .addGap(5, 5, 5)
                                .addGroup(m_jButtonsLayout
                                        .createParallelGroup(GroupLayout.Alignment.LEADING)
                                        .addComponent(jButton2, GroupLayout.PREFERRED_SIZE,
                                                GroupLayout.DEFAULT_SIZE,
                                                GroupLayout.PREFERRED_SIZE)
                                        .addComponent(m_jEdit, GroupLayout.PREFERRED_SIZE,
                                                GroupLayout.DEFAULT_SIZE,
                                                GroupLayout.PREFERRED_SIZE)
                                        .addComponent(m_jRefund, GroupLayout.PREFERRED_SIZE,
                                                GroupLayout.DEFAULT_SIZE,
                                                GroupLayout.PREFERRED_SIZE)
                                        .addComponent(m_jPrint, GroupLayout.PREFERRED_SIZE,
                                                GroupLayout.DEFAULT_SIZE,
                                                GroupLayout.PREFERRED_SIZE)
                                        .addGroup(GroupLayout.Alignment.TRAILING, m_jButtonsLayout
                                                .createSequentialGroup()
                                                .addComponent(m_jTicketId, GroupLayout.PREFERRED_SIZE,
                                                        GroupLayout.DEFAULT_SIZE,
                                                        GroupLayout.PREFERRED_SIZE)
                                                .addContainerGap()))));

        m_jOptions.add(m_jButtons);

        jPanel2.setLayout(new FlowLayout(FlowLayout.LEFT));
        m_jOptions.add(jPanel2);

        add(m_jOptions, BorderLayout.NORTH);

        m_jPanelTicket.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        m_jPanelTicket.setFont(new Font("Tahoma", 0, 12)); // NOI18N
        m_jPanelTicket.setLayout(new BorderLayout());
        add(m_jPanelTicket, BorderLayout.CENTER);

        jPanel3.setLayout(new BorderLayout());

        jPanel4.setLayout(new BoxLayout(jPanel4, BoxLayout.Y_AXIS));

        m_jKeys.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                m_jKeysActionPerformed();
            }
        });
        jPanel4.add(m_jKeys);

        jPanel5.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        jPanel5.setLayout(new GridBagLayout());

        jButton1.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/ok.png"))); // NOI18N
        jButton1.setToolTipText(AppLocal.getIntString("tooltip.edit.findticket")); // NOI18N
        jButton1.setFocusPainted(false);
        jButton1.setFocusable(false);
        jButton1.setMargin(new Insets(8, 14, 8, 14));
        jButton1.setPreferredSize(new Dimension(80, 45));
        jButton1.setRequestFocusEnabled(false);
        jButton1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton1ActionPerformed();
            }
        });
        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = GridBagConstraints.BOTH;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.weighty = 1.0;
        gridBagConstraints.insets = new Insets(0, 5, 0, 0);
        jPanel5.add(jButton1, gridBagConstraints);

        m_jTicketEditor.setFont(new Font("Arial", 0, 12)); // NOI18N
        m_jTicketEditor.setMinimumSize(new Dimension(100, 30));
        m_jTicketEditor.setPreferredSize(new Dimension(130, 30));
        gridBagConstraints = new GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        jPanel5.add(m_jTicketEditor, gridBagConstraints);

        jPanel4.add(jPanel5);

        jPanel3.add(jPanel4, BorderLayout.NORTH);

        buttonGroup1.add(jrbSales);
        jrbSales.setFont(new Font("Arial", 1, 14)); // NOI18N
        jrbSales.setText(AppLocal.getIntString("label.sales")); // NOI18N
        jrbSales.setToolTipText(AppLocal.getIntString("tooltip.edit.salesopt")); // NOI18N
        jrbSales.setFocusPainted(false);
        jrbSales.setFocusable(false);
        jrbSales.setRequestFocusEnabled(false);
        jPanel1.add(jrbSales);

        buttonGroup1.add(jrbRefunds);
        jrbRefunds.setFont(new Font("Arial", 1, 14)); // NOI18N
        jrbRefunds.setForeground(new Color(255, 0, 0));
        jrbRefunds.setText(AppLocal.getIntString("label.refunds")); // NOI18N
        jrbRefunds.setToolTipText(AppLocal.getIntString("tooltip.edit.refundopt")); // NOI18N
        jrbRefunds.setFocusPainted(false);
        jrbRefunds.setFocusable(false);
        jrbRefunds.setRequestFocusEnabled(false);
        jPanel1.add(jrbRefunds);

        jPanel3.add(jPanel1, BorderLayout.CENTER);

        add(jPanel3, BorderLayout.EAST);
    }

    private void m_jEditActionPerformed() {// GEN-FIRST:event_m_jEditActionPerformed

        m_ticketCopy = m_ticket;
        m_TicketsBagTicketBag.showEdit();
        m_panelticketedit.showCatalog();
        // Indicate that this a ticket in edit mode
        m_ticketCopy.setOldTicket(true);
        m_panelticketedit.setActiveTicket(m_ticket.copyTicket(), null);

    }// GEN-LAST:event_m_jEditActionPerformed

    private void m_jPrintActionPerformed() {// GEN-FIRST:event_m_jPrintActionPerformed

        printTicket(true);

    }// GEN-LAST:event_m_jPrintActionPerformed

    private void m_jRefundActionPerformed() {// GEN-FIRST:event_m_jRefundActionPerformed

        java.util.List aRefundLines = new ArrayList();

        for (int i = 0; i < m_ticket.getLinesCount(); i++) {
            TicketLineInfo newline = new TicketLineInfo(m_ticket.getLine(i));
            aRefundLines.add(newline);
        }

        m_ticketCopy = null;
        m_TicketsBagTicketBag.showRefund();
        m_panelticketedit.showRefundLines(aRefundLines);

        TicketInfo refundticket = new TicketInfo();
        refundticket.setTicketType(TicketInfo.RECEIPT_REFUND);
        refundticket.setTicketStatus(m_ticket.getTicketId());
        refundticket.setCustomer(m_ticket.getCustomer());
        refundticket.setPayments(m_ticket.getPayments());
        refundticket.setOldTicket(true);
        m_panelticketedit.setActiveTicket(refundticket, null);
    }// GEN-LAST:event_m_jRefundActionPerformed

    private void jButton1ActionPerformed() {// GEN-FIRST:event_jButton1ActionPerformed

        readTicket(m_jTicketEditor.getValue(), jrbSales.isSelected() ? 0 : 1);

    }// GEN-LAST:event_jButton1ActionPerformed

    private void m_jKeysActionPerformed() {// GEN-FIRST:event_m_jKeysActionPerformed

        readTicket(m_jTicketEditor.getValue(), jrbSales.isSelected() ? 0 : 1);

    }// GEN-LAST:event_m_jKeysActionPerformed

    private void jButton2ActionPerformed() {// GEN-FIRST:event_jButton2ActionPerformed
        JTicketsFinder finder = JTicketsFinder.getReceiptFinder(this, ticketLifecycleService, taxService, customerService);
        finder.setVisible(true);
        FindTicketsInfo selectedTicket = finder.getSelectedCustomer();
        if (selectedTicket == null) {
            m_jTicketEditor.reset();
            m_jTicketEditor.activate();
        } else {
            readTicket(selectedTicket.getTicketId(), selectedTicket.getTicketType());
        }
    }// GEN-LAST:event_jButton2ActionPerformed

    private ButtonGroup buttonGroup1;
    private JButton jButton1;
    private JButton jButton2;
    private JPanel jPanel1;
    private JPanel jPanel2;
    private JPanel jPanel3;
    private JPanel jPanel4;
    private JPanel jPanel5;
    private JRadioButton jrbRefunds;
    private JRadioButton jrbSales;
    private JPanel m_jButtons;
    private JButton m_jEdit;
    private com.openbravo.editor.JEditorKeys m_jKeys;
    private JPanel m_jOptions;
    private JPanel m_jPanelTicket;
    private JButton m_jPrint;
    private JButton m_jRefund;
    private com.openbravo.editor.JEditorIntegerPositive m_jTicketEditor;
    private JLabel m_jTicketId;

}
