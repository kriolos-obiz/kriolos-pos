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

package com.openbravo.pos.panels;

import com.openbravo.basic.AppLocal;
import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.MessageInf;
import com.openbravo.data.gui.TableRendererBasic;
import com.openbravo.format.Formats;
import com.openbravo.pos.admin.DataLogicSystem;
import com.openbravo.pos.cash.CashManagementService;
import com.openbravo.pos.cash.CashManagementServiceImpl;
import com.openbravo.pos.container.BeanFactoryApp;
import com.openbravo.pos.container.BeanFactoryException;
import com.openbravo.pos.reports.CashReprintModel;
import com.openbravo.pos.resources.ResourceService;
import com.openbravo.pos.scripting.ScriptEngine;
import com.openbravo.pos.scripting.ScriptException;
import com.openbravo.pos.scripting.ScriptFactory;
import com.openbravo.pos.spi.hardware.printer.TicketPrinterException;
import com.openbravo.pos.ticket.TicketParser;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.io.Serial;
import java.text.ParseException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Programmatic Swing panel for searching and reprinting closed cash reports.
 */
public class JPanelCloseMoneyReprint extends JPanel implements JPanelView, BeanFactoryApp {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final Logger LOGGER = Logger.getLogger(JPanelCloseMoneyReprint.class.getName());

    private AppView appView;
    private ResourceService resourceService;
    @Deprecated
    private DataLogicSystem dataLogicSystem;
    private CashManagementService cashManagementService;

    private CashReprintModel paymentsClosed = null;
    private TicketParser ticketParser;
    private Integer numOfNoSales = 0;

    // UI Components
    private JLabel jLabel11;
    private JTextField m_jSequence;
    private JButton webBtnFindSequence;
    private JLabel jLabel2;
    private JTextField m_jMinDate;
    private JLabel jLabel3;
    private JTextField m_jMaxDate;

    private JScrollPane m_jScrollTableTicket;
    private JTable m_jTicketTable;
    private JScrollPane m_jScrollSales;
    private JTable m_jsalestable;

    private JLabel jLabel1;
    private JTextField m_jCount;
    private JLabel jLabel5;
    private JTextField m_jSales;
    private JLabel jLabel6;
    private JTextField m_jSalesSubtotal;
    private JLabel jLabel12;
    private JTextField m_jSalesTaxes;
    private JLabel jLabel7;
    private JTextField m_jSalesTotal;
    private JLabel jLabel4;
    private JTextField m_jCash;
    private JLabel jLabel9;
    private JTextField m_jLinesRemoved;
    private JLabel jLabel8;
    private JTextField m_jNoCashSales;
    private JSeparator jSeparator1;
    private JButton m_jPrint;

    public JPanelCloseMoneyReprint() {
        initComponents();
        initDomainAdapters();
    }

    private void initDomainAdapters() {
        setName("kriolos:panels:close-money-reprint-panel");
        m_jSequence.setName("kriolos:panels:input-sequence");
        webBtnFindSequence.setName("kriolos:panels:btn-find-sequence");
        m_jMinDate.setName("kriolos:panels:input-min-date");
        m_jMaxDate.setName("kriolos:panels:input-max-date");
        m_jTicketTable.setName("kriolos:panels:table-tickets");
        m_jsalestable.setName("kriolos:panels:table-sales");
        m_jPrint.setName("kriolos:panels:btn-print");
    }

    @Override
    public void init(AppView app) throws BeanFactoryException {
        appView = app;
        resourceService = appView.getBean(ResourceService.class);
        dataLogicSystem = (resourceService instanceof DataLogicSystem) ? (DataLogicSystem) resourceService : null;
        ticketParser = appView.createTicketParser();
        cashManagementService = new CashManagementServiceImpl(appView.getSession());

        m_jTicketTable.setDefaultRenderer(Object.class, new TableRendererBasic(
                new Formats<?>[]{new FormatsPayment(), Formats.CURRENCY}));
        m_jTicketTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        m_jScrollTableTicket.getVerticalScrollBar().setPreferredSize(new Dimension(25, 25));
        m_jTicketTable.getTableHeader().setReorderingAllowed(false);
        m_jTicketTable.setRowHeight(25);
        m_jTicketTable.getSelectionModel().setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        m_jsalestable.setDefaultRenderer(Object.class, new TableRendererBasic(
                new Formats<?>[]{Formats.STRING, Formats.CURRENCY, Formats.CURRENCY, Formats.CURRENCY}));
        m_jsalestable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        m_jScrollSales.getVerticalScrollBar().setPreferredSize(new Dimension(25, 25));
        m_jsalestable.getTableHeader().setReorderingAllowed(false);
        m_jsalestable.setRowHeight(25);
        m_jsalestable.getSelectionModel().setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        m_jPrint.setEnabled(false);
    }

    @Override
    public Object getBean() {
        return this;
    }

    @Override
    public JComponent getComponent() {
        return this;
    }

    @Override
    public String getTitle() {
        return AppLocal.getIntString("Menu.CloseTPV");
    }

    @Override
    public void activate() throws BasicException {
        // loadData();
    }

    @Override
    public boolean deactivate() {
        return true;
    }

    public String getInputSequence() {
        return m_jSequence.getText();
    }

    private void loadData() throws BasicException {
        m_jSequence.setText(null);
        m_jMinDate.setText(null);
        m_jMaxDate.setText(null);

        m_jCount.setText(null);
        m_jCash.setText(null);

        m_jSales.setText(null);
        m_jSalesSubtotal.setText(null);
        m_jSalesTaxes.setText(null);
        m_jSalesTotal.setText(null);

        m_jTicketTable.setModel(new DefaultTableModel());
        m_jsalestable.setModel(new DefaultTableModel());

        paymentsClosed = CashReprintModel.loadInstance(appView);

        if (paymentsClosed != null && (paymentsClosed.getPayments() > 0 || paymentsClosed.getSales() > 0)) {
            m_jSequence.setText(paymentsClosed.printSequence());
            m_jMinDate.setText(paymentsClosed.printDateStart());
            m_jMaxDate.setText(paymentsClosed.printDateEnd());

            m_jPrint.setEnabled(true);

            m_jCount.setText(paymentsClosed.printPayments());
            m_jCash.setText(paymentsClosed.printPaymentsTotal());

            m_jSales.setText(paymentsClosed.printSales());
            m_jSalesSubtotal.setText(paymentsClosed.printSalesBase());
            m_jSalesTaxes.setText(paymentsClosed.printSalesTaxes());
            m_jSalesTotal.setText(paymentsClosed.printSalesTotal());

            m_jTicketTable.setModel(paymentsClosed.getPaymentsReprintModel());

            TableColumnModel jColumns = m_jTicketTable.getColumnModel();
            jColumns.getColumn(0).setPreferredWidth(225);
            jColumns.getColumn(0).setResizable(false);
            jColumns.getColumn(1).setPreferredWidth(100);
            jColumns.getColumn(1).setResizable(false);

            m_jsalestable.setModel(paymentsClosed.getSalesModel());

            jColumns = m_jsalestable.getColumnModel();
            jColumns.getColumn(0).setPreferredWidth(125);
            jColumns.getColumn(0).setResizable(false);
            jColumns.getColumn(1).setPreferredWidth(100);
            jColumns.getColumn(1).setResizable(false);
            jColumns.getColumn(2).setPreferredWidth(100);
            jColumns.getColumn(2).setResizable(false);

            numOfNoSales = 0;
            Integer numOfLinesRemoved = 0;
            try {
                numOfNoSales = cashManagementService.getNumOfNoSales(paymentsClosed.getDateStart());
                numOfLinesRemoved = cashManagementService.getNumOfVoidLines(paymentsClosed.getDateStart());
            } catch (BasicException ex) {
                LOGGER.log(Level.WARNING, "Exception on loading Close Cash data: ", ex);
            }

            m_jLinesRemoved.setText(numOfLinesRemoved.toString());
            m_jNoCashSales.setText(numOfNoSales.toString());
        }
    }

    private void printPayments(String report) {
        String sresource = (resourceService != null) ? resourceService.getResourceAsXML(report) : null;
        if (sresource == null) {
            var msg = new MessageInf(MessageInf.SGN_WARNING, AppLocal.getIntString("message.cannotprintticket"));
            msg.show(this);
        } else {
            try {
                ScriptEngine script = ScriptFactory.getScriptEngine(ScriptFactory.VELOCITY);
                script.put("payments", paymentsClosed);
                script.put("nosales", numOfNoSales.toString());
                ticketParser.printTicket(script.eval(sresource).toString());
            } catch (ScriptException | TicketPrinterException e) {
                LOGGER.log(Level.SEVERE, "Exception printPayments: ", e);
                var msg = new MessageInf(MessageInf.SGN_WARNING, AppLocal.getIntString("message.cannotprintticket"), e);
                msg.show(this);
            }
        }
    }

    private static class FormatsPayment extends Formats<Object> {
        @Override
        protected String formatValueInt(Object value) {
            return AppLocal.getIntString("transpayment." + (String) value);
        }

        @Override
        protected Object parseValueInt(String value) throws ParseException {
            return value;
        }

        @Override
        public int getAlignment() {
            return SwingConstants.LEFT;
        }
    }

    private void initComponents() {
        setLayout(new BorderLayout());

        var mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        mainPanel.setPreferredSize(new Dimension(700, 500));

        Font labelFont = new Font("Arial", Font.PLAIN, 14);
        Font tableFont = new Font("Arial", Font.PLAIN, 12);

        // North Header: Sequence search & date range
        var headerPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));

        jLabel11 = createLabel(AppLocal.getIntString("label.sequence"), 125, labelFont);
        headerPanel.add(jLabel11);

        m_jSequence = createReadOnlyField(150, labelFont);
        headerPanel.add(m_jSequence);

        webBtnFindSequence = new JButton();
        webBtnFindSequence.setFont(labelFont);
        var searchIcon = getClass().getResource("/com/openbravo/images/search32.png");
        if (searchIcon != null) {
            webBtnFindSequence.setIcon(new ImageIcon(searchIcon));
        }
        webBtnFindSequence.setPreferredSize(new Dimension(80, 45));
        webBtnFindSequence.addActionListener(this::webBtnFindSequenceActionPerformed);
        headerPanel.add(webBtnFindSequence);

        jLabel2 = createLabel(AppLocal.getIntString("label.StartDate"), 125, labelFont);
        headerPanel.add(jLabel2);

        m_jMinDate = createReadOnlyField(150, labelFont);
        headerPanel.add(m_jMinDate);

        jLabel3 = createLabel(AppLocal.getIntString("label.EndDate"), 125, labelFont);
        headerPanel.add(jLabel3);

        m_jMaxDate = createReadOnlyField(150, labelFont);
        headerPanel.add(m_jMaxDate);

        mainPanel.add(headerPanel, BorderLayout.NORTH);

        // Center: Tables (Left) + Summary Metrics (Right)
        var centerSplit = new JPanel(new BorderLayout(12, 8));

        var tablesPanel = new JPanel(new BorderLayout(8, 8));

        m_jTicketTable = new JTable(new DefaultTableModel());
        m_jTicketTable.setFont(tableFont);
        m_jTicketTable.setFocusable(false);
        m_jTicketTable.setIntercellSpacing(new Dimension(0, 1));
        m_jTicketTable.setRequestFocusEnabled(false);

        m_jScrollTableTicket = new JScrollPane(m_jTicketTable);
        m_jScrollTableTicket.setBorder(null);
        m_jScrollTableTicket.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        m_jScrollTableTicket.setMinimumSize(new Dimension(350, 140));
        m_jScrollTableTicket.setPreferredSize(new Dimension(350, 180));
        tablesPanel.add(m_jScrollTableTicket, BorderLayout.NORTH);

        m_jsalestable = new JTable(new DefaultTableModel());
        m_jsalestable.setFont(tableFont);
        m_jsalestable.setFocusable(false);
        m_jsalestable.setIntercellSpacing(new Dimension(0, 1));
        m_jsalestable.setRequestFocusEnabled(false);

        m_jScrollSales = new JScrollPane(m_jsalestable);
        m_jScrollSales.setBorder(null);
        m_jScrollSales.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        m_jScrollSales.setPreferredSize(new Dimension(350, 180));
        tablesPanel.add(m_jScrollSales, BorderLayout.CENTER);

        centerSplit.add(tablesPanel, BorderLayout.CENTER);

        // Right Summary Form
        var summaryPanel = new JPanel(new GridBagLayout());
        var gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        jLabel1 = createLabel(AppLocal.getIntString("label.Tickets"), 150, labelFont);
        m_jCount = createReadOnlyField(150, labelFont);
        addSummaryRow(summaryPanel, gbc, 0, jLabel1, m_jCount);

        jLabel5 = createLabel(AppLocal.getIntString("label.sales"), 150, labelFont);
        m_jSales = createReadOnlyField(150, labelFont);
        addSummaryRow(summaryPanel, gbc, 1, jLabel5, m_jSales);

        jLabel6 = createLabel(AppLocal.getIntString("label.totalnet"), 150, labelFont);
        m_jSalesSubtotal = createReadOnlyField(150, labelFont);
        addSummaryRow(summaryPanel, gbc, 2, jLabel6, m_jSalesSubtotal);

        jLabel12 = createLabel(AppLocal.getIntString("label.taxes"), 150, labelFont);
        m_jSalesTaxes = createReadOnlyField(150, labelFont);
        addSummaryRow(summaryPanel, gbc, 3, jLabel12, m_jSalesTaxes);

        jLabel7 = createLabel(AppLocal.getIntString("label.total"), 150, labelFont);
        m_jSalesTotal = createReadOnlyField(150, labelFont);
        addSummaryRow(summaryPanel, gbc, 4, jLabel7, m_jSalesTotal);

        jLabel4 = createLabel(AppLocal.getIntString("label.money"), 150, labelFont);
        m_jCash = createReadOnlyField(150, labelFont);
        addSummaryRow(summaryPanel, gbc, 5, jLabel4, m_jCash);

        jSeparator1 = new JSeparator();
        gbc.gridx = 0;
        gbc.gridy = 6;
        gbc.gridwidth = 2;
        summaryPanel.add(jSeparator1, gbc);
        gbc.gridwidth = 1;

        jLabel9 = createLabel(AppLocal.getIntString("label.linevoids"), 150, labelFont);
        m_jLinesRemoved = createReadOnlyField(150, labelFont);
        addSummaryRow(summaryPanel, gbc, 7, jLabel9, m_jLinesRemoved);

        jLabel8 = createLabel(AppLocal.getIntString("label.nocashsales"), 150, labelFont);
        m_jNoCashSales = createReadOnlyField(150, labelFont);
        addSummaryRow(summaryPanel, gbc, 8, jLabel8, m_jNoCashSales);

        centerSplit.add(summaryPanel, BorderLayout.EAST);
        mainPanel.add(centerSplit, BorderLayout.CENTER);

        // South Action Bar
        var footerPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        m_jPrint = new JButton();
        m_jPrint.setFont(tableFont);
        var printIcon = getClass().getResource("/com/openbravo/images/printer.png");
        if (printIcon != null) {
            m_jPrint.setIcon(new ImageIcon(printIcon));
        }
        m_jPrint.setText(AppLocal.getIntString("button.print"));
        m_jPrint.setToolTipText(AppLocal.getIntString("tooltip.btn.closecash"));
        m_jPrint.setEnabled(false);
        m_jPrint.setPreferredSize(new Dimension(150, 45));
        m_jPrint.addActionListener(this::m_jPrintActionPerformed);
        footerPanel.add(m_jPrint);

        mainPanel.add(footerPanel, BorderLayout.SOUTH);
        add(mainPanel, BorderLayout.CENTER);
    }

    private static JLabel createLabel(String text, int width, Font font) {
        var label = new JLabel(text);
        label.setFont(font);
        label.setHorizontalAlignment(SwingConstants.LEFT);
        label.setPreferredSize(new Dimension(width, 30));
        return label;
    }

    private static JTextField createReadOnlyField(int width, Font font) {
        var field = new JTextField();
        field.setEditable(false);
        field.setFont(font);
        field.setHorizontalAlignment(SwingConstants.RIGHT);
        field.setPreferredSize(new Dimension(width, 30));
        return field;
    }

    private static void addSummaryRow(JPanel panel, GridBagConstraints gbc, int row, JLabel label, JTextField field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.0;
        panel.add(label, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        panel.add(field, gbc);
    }

    private void m_jPrintActionPerformed(ActionEvent evt) {
        printPayments("Printer.CloseCash");
    }

    private void webBtnFindSequenceActionPerformed(ActionEvent evt) {
        try {
            m_jPrint.setEnabled(false);

            loadData();

            if (m_jCount.getText() != null && !m_jCount.getText().isEmpty()) {
                m_jPrint.setEnabled(true);
            } else {
                m_jPrint.setEnabled(false);
                JOptionPane.showMessageDialog(this,
                        AppLocal.getIntString("Nope"),
                        AppLocal.getIntString("message.title"),
                        JOptionPane.OK_OPTION);
            }
            repaint();
        } catch (BasicException ex) {
            LOGGER.log(Level.SEVERE, "Exception BtnFindSequenceAction: ", ex);
        }
    }

    // Component Getters for Automation & Testing
    public JButton getBtnFindSequence() {
        return webBtnFindSequence;
    }

    public JButton getBtnPrint() {
        return m_jPrint;
    }

    public JTextField getTxtSequence() {
        return m_jSequence;
    }

    public JTextField getTxtMinDate() {
        return m_jMinDate;
    }

    public JTextField getTxtMaxDate() {
        return m_jMaxDate;
    }

    public JTable getTicketTable() {
        return m_jTicketTable;
    }

    public JTable getSalesTable() {
        return m_jsalestable;
    }
}
