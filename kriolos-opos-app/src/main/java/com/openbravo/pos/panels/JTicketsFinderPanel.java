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

import com.openbravo.basic.BasicException;
import com.openbravo.beans.JCalendarPanel2;
import com.openbravo.data.gui.ComboBoxValModel;
import com.openbravo.data.gui.ListQBFModelNumber;
import com.openbravo.data.gui.MessageInf;
import com.openbravo.data.gui.modal.PosUIModal;
import com.openbravo.data.loader.QBFCompareEnum;
import com.openbravo.data.user.EditorCreator;
import com.openbravo.data.user.ListProvider;
import com.openbravo.data.user.ListProviderCreator;
import com.openbravo.editor.JEditorCurrency;
import com.openbravo.editor.JEditorIntegerPositive;
import com.openbravo.editor.JEditorKeys;
import com.openbravo.format.Formats;
import com.openbravo.pos.customers.CustomerInfo;
import com.openbravo.pos.customers.CustomerService;
import com.openbravo.pos.customers.DataLogicCustomers;
import com.openbravo.pos.customers.JCustomerFinderPanel;
import com.openbravo.basic.AppLocal;
import com.openbravo.pos.sales.DataLogicSales;
import com.openbravo.pos.inventory.TaxCategoryInfo;
import com.openbravo.pos.sales.TaxService;
import com.openbravo.pos.sales.TicketLifecycleService;
import com.openbravo.pos.ticket.FindTicketsInfo;
import com.openbravo.pos.ticket.FindTicketsRenderer;

import java.awt.BorderLayout;
import java.awt.Color;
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
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.AbstractListModel;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.ListSelectionEvent;

/**
 * Panel-First modal for finding tickets, managed via {@link PosUIModal}.
 * Fully modernized with pure programmatic Swing layout (zero NetBeans form coupling).
 *
 * @author KriolOS
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class JTicketsFinderPanel extends JPanel implements EditorCreator<Object> {

    @Serial
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(JTicketsFinderPanel.class.getName());

    private ListProvider lpr;
    private ComboBoxValModel<TaxCategoryInfo> m_CategoryModel;
    private TicketLifecycleService ticketLifecycleService;
    private TaxService taxService;
    private CustomerService customerService;
    private DataLogicCustomers dlCustomers;
    private FindTicketsInfo selectedTicket;
    private PosUIModal modalContext;

    // Visual Controls
    private JLabel jLabel1;
    private JEditorIntegerPositive jtxtTicketID;
    private JComboBox<String> jComboBoxTicket;

    private JLabel jLabel3;
    private JTextField jTxtStartDate;
    private JButton btnDateStart;

    private JLabel jLabel4;
    private JTextField jTxtEndDate;
    private JButton btnDateEnd;

    private JLabel labelCustomer;
    private JTextField jtxtCustomer;
    private JButton btnCustomer;

    private JLabel jLabel6;
    private JComboBox<TaxCategoryInfo> jcboUser;

    private JLabel jLabel7;
    private JComboBox<Object> jcboMoney;
    private JEditorCurrency jtxtMoney;

    private JButton jbtnReset;
    private JButton jbtnExecute;
    private JList<FindTicketsInfo> jListTickets;
    private JScrollPane jScrollPane1;

    private JEditorKeys m_jKeys;
    private JLabel jLblTicketCount;
    private JLabel jLblReturnCount;

    private JButton jcmdCancel;
    private JButton jcmdOK;

    public JTicketsFinderPanel() {
        initComponents();
        initDomainAdapters();
    }

    public JTicketsFinderPanel(TicketLifecycleService ticketLifecycleService, TaxService taxService, CustomerService customerService) {
        initComponents();
        init(ticketLifecycleService, taxService, customerService);
        initDomainAdapters();
    }

    @Deprecated
    public JTicketsFinderPanel(TicketLifecycleService ticketLifecycleService, TaxService taxService, DataLogicCustomers dlCustomers) {
        this(ticketLifecycleService, taxService, (CustomerService) dlCustomers);
    }

    @Deprecated
    public JTicketsFinderPanel(DataLogicSales dlSales, DataLogicCustomers dlCustomers) {
        this((TicketLifecycleService) dlSales, (TaxService) dlSales, (CustomerService) dlCustomers);
    }

    private void initDomainAdapters() {
        setName("kriolos:tickets:finder-panel");
        jbtnExecute.setName("kriolos:tickets:btn-execute");
        jbtnReset.setName("kriolos:tickets:btn-reset");
        jcmdOK.setName("kriolos:tickets:btn-ok");
        jcmdCancel.setName("kriolos:tickets:btn-cancel");
        jListTickets.setName("kriolos:tickets:list-tickets");

        jtxtTicketID.setName("kriolos:tickets:input-ticketid");
        jComboBoxTicket.setName("kriolos:tickets:combo-ticket-type");
        jTxtStartDate.setName("kriolos:tickets:input-start-date");
        btnDateStart.setName("kriolos:tickets:btn-start-date");
        jTxtEndDate.setName("kriolos:tickets:input-end-date");
        btnDateEnd.setName("kriolos:tickets:btn-end-date");
        jtxtCustomer.setName("kriolos:tickets:input-customer");
        btnCustomer.setName("kriolos:tickets:btn-customer");
        jcboUser.setName("kriolos:tickets:combo-user");
        jcboMoney.setName("kriolos:tickets:combo-money");
        jtxtMoney.setName("kriolos:tickets:input-money");
        m_jKeys.setName("kriolos:tickets:keys");
        jLblTicketCount.setName("kriolos:tickets:lbl-count");
        jLblReturnCount.setName("kriolos:tickets:lbl-return-count");
    }

    public void setModalContext(PosUIModal modalContext) {
        this.modalContext = modalContext;
    }

    public static FindTicketsInfo show(Component parent, TicketLifecycleService ticketLifecycleService, TaxService taxService, CustomerService customerService) {
        JTicketsFinderPanel panel = new JTicketsFinderPanel(ticketLifecycleService, taxService, customerService);
        PosUIModal modal = PosUIModal.create(parent, panel)
                .setTitle(AppLocal.getIntString("form.tickettitle"))
                .setPreferredSize(new Dimension(758, 634))
                .setModal(true)
                .setResizable(true);
        panel.setModalContext(modal);
        modal.show();
        return panel.getSelectedTicket();
    }

    @Deprecated
    public static FindTicketsInfo show(Component parent, TicketLifecycleService ticketLifecycleService, TaxService taxService, DataLogicCustomers dlCustomers) {
        return show(parent, ticketLifecycleService, taxService, (CustomerService) dlCustomers);
    }

    @Deprecated
    public static FindTicketsInfo show(Component parent, DataLogicSales dlSales, DataLogicCustomers dlCustomers) {
        return show(parent, (TicketLifecycleService) dlSales, (TaxService) dlSales, (CustomerService) dlCustomers);
    }

    public FindTicketsInfo getSelectedTicket() {
        return selectedTicket;
    }

    public FindTicketsInfo getSelectedCustomer() {
        return selectedTicket;
    }

    public void init(TicketLifecycleService ticketLifecycleService, TaxService taxService, CustomerService customerService) {
        this.ticketLifecycleService = ticketLifecycleService;
        this.taxService = taxService;
        this.customerService = customerService;
        if (customerService instanceof DataLogicCustomers) {
            this.dlCustomers = (DataLogicCustomers) customerService;
        }

        jScrollPane1.getVerticalScrollBar().setPreferredSize(new Dimension(35, 35));

        jtxtTicketID.addEditorKeys(m_jKeys);
        jtxtMoney.addEditorKeys(m_jKeys);

        lpr = new ListProviderCreator(ticketLifecycleService != null ? ticketLifecycleService.getTicketsList() : null, this);

        jListTickets.setCellRenderer(new FindTicketsRenderer());

        if (getRootPane() != null) {
            getRootPane().setDefaultButton(jcmdOK);
        }

        initCombos();
        defaultValues();

        selectedTicket = null;
    }

    public void executeSearch() {
        jLblTicketCount.setVisible(false);
        jLblReturnCount.setVisible(false);
        jLblTicketCount.setText(null);

        if (lpr == null) {
            return;
        }

        try {
            jListTickets.setModel(new MyListData(lpr.loadData()));
            if (jListTickets.getModel().getSize() > 0) {
                String count = String.valueOf(jListTickets.getModel().getSize());
                jLblTicketCount.setVisible(true);
                jLblReturnCount.setVisible(true);
                jListTickets.setSelectedIndex(0);
                jLblTicketCount.setText(count);
            }
        } catch (BasicException e) {
            LOGGER.log(Level.WARNING, "Exception loading ticket search data", e);
        }
    }

    private void initCombos() {
        String[] values = new String[]{
                AppLocal.getIntString("label.sales"),
                AppLocal.getIntString("label.refunds"),
                AppLocal.getIntString("label.all")
        };
        jComboBoxTicket.setModel(new DefaultComboBoxModel<>(values));

        jcboMoney.setModel(ListQBFModelNumber.getMandatoryNumber());

        List<TaxCategoryInfo> taxCategoryList = taxService != null
                ? new ArrayList<>(taxService.getTaxCategoriesListAll())
                : new ArrayList<>();
        taxCategoryList.add(0, null);

        m_CategoryModel = new ComboBoxValModel<>(taxCategoryList);
        jcboUser.setModel(m_CategoryModel);
    }

    private void defaultValues() {
        jListTickets.setModel(new MyListData(new ArrayList<>()));
        jcboUser.setSelectedItem(null);
        jtxtTicketID.reset();
        jtxtTicketID.activate();
        jTxtStartDate.setText(null);
        jTxtEndDate.setText(null);
        jtxtCustomer.setText(null);
        jComboBoxTicket.setSelectedIndex(0);

        jcboMoney.setSelectedItem(((ListQBFModelNumber) jcboMoney.getModel()).getElementAt(0));
        jcboMoney.revalidate();
        jcboMoney.repaint();
        jtxtMoney.reset();

        jLblTicketCount.setVisible(false);
        jLblReturnCount.setVisible(false);
        jLblTicketCount.setText(null);

        Calendar now = Calendar.getInstance();
        now.set(Calendar.HOUR, 0);
        now.set(Calendar.MINUTE, 0);
        now.set(Calendar.SECOND, 0);
        now.set(Calendar.HOUR_OF_DAY, 0);
        jTxtStartDate.setText(Formats.DATETIME.formatValue(now.getTime()));
        repaint();
    }

    @Override
    public Object createValue() throws BasicException {
        Object[] afilter = new Object[14];

        if (jtxtTicketID.getText() == null || jtxtTicketID.getText().isEmpty()) {
            afilter[0] = QBFCompareEnum.COMP_NONE;
            afilter[1] = null;
        } else {
            afilter[0] = QBFCompareEnum.COMP_EQUALS;
            afilter[1] = jtxtTicketID.getValue();
        }

        switch (jComboBoxTicket.getSelectedIndex()) {
            case 2 -> {
                afilter[2] = QBFCompareEnum.COMP_DISTINCT;
                afilter[3] = 2;
            }
            case 0 -> {
                afilter[2] = QBFCompareEnum.COMP_EQUALS;
                afilter[3] = 0;
            }
            case 1 -> {
                afilter[2] = QBFCompareEnum.COMP_EQUALS;
                afilter[3] = 1;
            }
            default -> {
            }
        }

        afilter[5] = jtxtMoney.getValue();
        afilter[4] = afilter[5] == null ? QBFCompareEnum.COMP_NONE : jcboMoney.getSelectedItem();

        Object startdate = Formats.TIMESTAMP.parseValue(jTxtStartDate.getText());
        Object enddate = Formats.TIMESTAMP.parseValue(jTxtEndDate.getText());

        afilter[6] = (startdate == null) ? QBFCompareEnum.COMP_NONE : QBFCompareEnum.COMP_GREATEROREQUALS;
        afilter[7] = startdate;
        afilter[8] = (enddate == null) ? QBFCompareEnum.COMP_NONE : QBFCompareEnum.COMP_LESS;
        afilter[9] = enddate;

        if (jcboUser.getSelectedItem() == null) {
            afilter[10] = QBFCompareEnum.COMP_NONE;
            afilter[11] = null;
        } else {
            afilter[10] = QBFCompareEnum.COMP_EQUALS;
            afilter[11] = ((TaxCategoryInfo) jcboUser.getSelectedItem()).getName();
        }

        if (jtxtCustomer.getText() == null || jtxtCustomer.getText().isEmpty()) {
            afilter[12] = QBFCompareEnum.COMP_NONE;
            afilter[13] = null;
        } else {
            afilter[12] = QBFCompareEnum.COMP_RE;
            afilter[13] = "%" + jtxtCustomer.getText() + "%";
        }

        return afilter;
    }

    private static class MyListData extends AbstractListModel<FindTicketsInfo> {

        @Serial
        private static final long serialVersionUID = 1L;

        private final List<FindTicketsInfo> m_data;

        public MyListData(List data) {
            m_data = data != null ? data : new ArrayList<>();
        }

        @Override
        public FindTicketsInfo getElementAt(int index) {
            return m_data.get(index);
        }

        @Override
        public int getSize() {
            return m_data.size();
        }
    }

    public void setStartDate(Date d) {
        jTxtStartDate.setText(Formats.TIMESTAMP.formatValue(d));
    }

    public void setEndDate(Date d) {
        jTxtEndDate.setText(Formats.TIMESTAMP.formatValue(d));
    }

    private void initComponents() {
        setLayout(new BorderLayout());

        // Center Area: Filter parameters grid on North, Tickets List on Center
        var centerContainer = new JPanel(new BorderLayout());

        var filtersPanel = new JPanel(new GridBagLayout());
        filtersPanel.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        var gbc = new GridBagConstraints();
        gbc.insets = new Insets(3, 4, 3, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        Font labelFont = new Font("Arial", Font.PLAIN, 14);
        Font editorFont = new Font("Arial", Font.PLAIN, 14);
        Font textFont = new Font("Arial", Font.PLAIN, 12);

        // Row 0: Ticket ID + Ticket Type combo
        jLabel1 = new JLabel(AppLocal.getIntString("label.ticketid"));
        jLabel1.setFont(labelFont);
        jLabel1.setPreferredSize(new Dimension(100, 30));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0.0;
        filtersPanel.add(jLabel1, gbc);

        var ticketIdPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        jtxtTicketID = new JEditorIntegerPositive();
        jtxtTicketID.setFont(textFont);
        jtxtTicketID.setPreferredSize(new Dimension(150, 30));
        ticketIdPanel.add(jtxtTicketID);

        jComboBoxTicket = new JComboBox<>();
        jComboBoxTicket.setFont(labelFont);
        jComboBoxTicket.setPreferredSize(new Dimension(150, 30));
        ticketIdPanel.add(jComboBoxTicket);

        gbc.gridx = 1;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        filtersPanel.add(ticketIdPanel, gbc);

        // Row 1: Start Date + Calendar button
        jLabel3 = new JLabel(AppLocal.getIntString("label.StartDate"));
        jLabel3.setFont(labelFont);
        jLabel3.setPreferredSize(new Dimension(100, 30));
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0.0;
        filtersPanel.add(jLabel3, gbc);

        var startDatePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        jTxtStartDate = new JTextField();
        jTxtStartDate.setFont(textFont);
        jTxtStartDate.setPreferredSize(new Dimension(150, 30));
        startDatePanel.add(jTxtStartDate);

        btnDateStart = new JButton();
        var dateIcon = getClass().getResource("/com/openbravo/images/date.png");
        if (dateIcon != null) {
            btnDateStart.setIcon(new ImageIcon(dateIcon));
        }
        btnDateStart.setToolTipText("Open Calendar");
        btnDateStart.setPreferredSize(new Dimension(100, 30));
        btnDateStart.addActionListener(this::btnDateStartActionPerformed);
        startDatePanel.add(btnDateStart);

        gbc.gridx = 1;
        gbc.gridy = 1;
        gbc.weightx = 1.0;
        filtersPanel.add(startDatePanel, gbc);

        // Row 2: End Date + Calendar button
        jLabel4 = new JLabel(AppLocal.getIntString("label.EndDate"));
        jLabel4.setFont(labelFont);
        jLabel4.setPreferredSize(new Dimension(100, 30));
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.weightx = 0.0;
        filtersPanel.add(jLabel4, gbc);

        var endDatePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        jTxtEndDate = new JTextField();
        jTxtEndDate.setFont(textFont);
        jTxtEndDate.setPreferredSize(new Dimension(150, 30));
        endDatePanel.add(jTxtEndDate);

        btnDateEnd = new JButton();
        if (dateIcon != null) {
            btnDateEnd.setIcon(new ImageIcon(dateIcon));
        }
        btnDateEnd.setToolTipText("Open Calendar");
        btnDateEnd.setPreferredSize(new Dimension(100, 30));
        btnDateEnd.addActionListener(this::btnDateEndActionPerformed);
        endDatePanel.add(btnDateEnd);

        gbc.gridx = 1;
        gbc.gridy = 2;
        gbc.weightx = 1.0;
        filtersPanel.add(endDatePanel, gbc);

        // Row 3: Customer + Customer picker button
        labelCustomer = new JLabel(AppLocal.getIntString("label.customer"));
        labelCustomer.setFont(labelFont);
        labelCustomer.setPreferredSize(new Dimension(100, 30));
        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.weightx = 0.0;
        filtersPanel.add(labelCustomer, gbc);

        var customerPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        jtxtCustomer = new JTextField();
        jtxtCustomer.setFont(textFont);
        jtxtCustomer.setPreferredSize(new Dimension(150, 30));
        customerPanel.add(jtxtCustomer);

        btnCustomer = new JButton();
        var customerIcon = getClass().getResource("/com/openbravo/images/customer_sml.png");
        if (customerIcon != null) {
            btnCustomer.setIcon(new ImageIcon(customerIcon));
        }
        btnCustomer.setToolTipText("Open Customers");
        btnCustomer.setFocusPainted(false);
        btnCustomer.setFocusable(false);
        btnCustomer.setMargin(new Insets(8, 14, 8, 14));
        btnCustomer.setPreferredSize(new Dimension(100, 30));
        btnCustomer.setRequestFocusEnabled(false);
        btnCustomer.addActionListener(this::btnCustomerActionPerformed);
        customerPanel.add(btnCustomer);

        gbc.gridx = 1;
        gbc.gridy = 3;
        gbc.weightx = 1.0;
        filtersPanel.add(customerPanel, gbc);

        // Row 4: Tax / User combo
        jLabel6 = new JLabel(AppLocal.getIntString("label.user"));
        jLabel6.setFont(labelFont);
        jLabel6.setPreferredSize(new Dimension(100, 30));
        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.weightx = 0.0;
        filtersPanel.add(jLabel6, gbc);

        jcboUser = new JComboBox<>();
        jcboUser.setFont(labelFont);
        jcboUser.setPreferredSize(new Dimension(220, 30));
        gbc.gridx = 1;
        gbc.gridy = 4;
        gbc.weightx = 1.0;
        filtersPanel.add(jcboUser, gbc);

        // Row 5: Total Cash + Comparator combo + Money editor
        jLabel7 = new JLabel(AppLocal.getIntString("label.totalcash"));
        jLabel7.setFont(labelFont);
        jLabel7.setPreferredSize(new Dimension(100, 30));
        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.weightx = 0.0;
        filtersPanel.add(jLabel7, gbc);

        var moneyPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        jcboMoney = new JComboBox<>();
        jcboMoney.setFont(labelFont);
        jcboMoney.setPreferredSize(new Dimension(150, 30));
        moneyPanel.add(jcboMoney);

        jtxtMoney = new JEditorCurrency();
        jtxtMoney.setFont(editorFont);
        jtxtMoney.setPreferredSize(new Dimension(150, 30));
        moneyPanel.add(jtxtMoney);

        gbc.gridx = 1;
        gbc.gridy = 5;
        gbc.weightx = 1.0;
        filtersPanel.add(moneyPanel, gbc);

        centerContainer.add(filtersPanel, BorderLayout.PAGE_START);

        // Results Container: Buttons on North, JList on Center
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
        jbtnExecute.setFocusable(false);
        jbtnExecute.setPreferredSize(new Dimension(110, 45));
        jbtnExecute.setRequestFocusEnabled(false);
        jbtnExecute.addActionListener(this::jbtnExecuteActionPerformed);
        filterButtonsPanel.add(jbtnExecute);

        resultsPanel.add(filterButtonsPanel, BorderLayout.PAGE_START);

        jListTickets = new JList<>();
        jListTickets.setFont(new Font("Arial", Font.PLAIN, 14));
        jListTickets.setFocusable(false);
        jListTickets.setRequestFocusEnabled(false);
        jListTickets.setVisibleRowCount(6);
        jListTickets.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent evt) {
                jListTicketsMouseClicked(evt);
            }
        });
        jListTickets.addListSelectionListener(this::jListTicketsValueChanged);

        jScrollPane1 = new JScrollPane(jListTickets);
        jScrollPane1.setPreferredSize(new Dimension(258, 60));
        resultsPanel.add(jScrollPane1, BorderLayout.CENTER);

        centerContainer.add(resultsPanel, BorderLayout.CENTER);
        add(centerContainer, BorderLayout.CENTER);

        // East Area: Action buttons, Keypad, and Count badges
        var eastContainer = new JPanel(new BorderLayout());
        eastContainer.setPreferredSize(new Dimension(300, 250));

        var actionButtonsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 5));
        actionButtonsPanel.setPreferredSize(new Dimension(290, 55));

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

        eastContainer.add(actionButtonsPanel, BorderLayout.NORTH);

        var keypadPanel = new JPanel(new BorderLayout());
        m_jKeys = new JEditorKeys();
        m_jKeys.setPreferredSize(new Dimension(290, 300));
        keypadPanel.add(m_jKeys, BorderLayout.CENTER);

        var countBadgePanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 5));
        countBadgePanel.setPreferredSize(new Dimension(290, 60));

        jLblTicketCount = new JLabel();
        jLblTicketCount.setBackground(new Color(51, 204, 255));
        jLblTicketCount.setFont(new Font("Century Gothic", Font.PLAIN, 18));
        jLblTicketCount.setForeground(Color.WHITE);
        jLblTicketCount.setHorizontalAlignment(SwingConstants.CENTER);
        jLblTicketCount.setBorder(BorderFactory.createLineBorder(new Color(51, 204, 255)));
        jLblTicketCount.setOpaque(true);
        jLblTicketCount.setPreferredSize(new Dimension(80, 50));
        jLblTicketCount.setVisible(false);
        countBadgePanel.add(jLblTicketCount);

        jLblReturnCount = new JLabel();
        jLblReturnCount.setFont(new Font("Arial", Font.PLAIN, 14));
        jLblReturnCount.setText(AppLocal.getIntString("label.ticketsfound"));
        jLblReturnCount.setBorder(BorderFactory.createLineBorder(new Color(0, 204, 255)));
        jLblReturnCount.setPreferredSize(new Dimension(100, 50));
        jLblReturnCount.setVisible(false);
        countBadgePanel.add(jLblReturnCount);

        keypadPanel.add(countBadgePanel, BorderLayout.SOUTH);
        eastContainer.add(keypadPanel, BorderLayout.CENTER);

        add(eastContainer, BorderLayout.LINE_END);
    }

    private void jcmdOKActionPerformed(ActionEvent evt) {
        selectedTicket = jListTickets.getSelectedValue();
        if (modalContext != null) {
            modalContext.setResult(selectedTicket);
            modalContext.close();
        }
    }

    private void jcmdCancelActionPerformed(ActionEvent evt) {
        selectedTicket = null;
        if (modalContext != null) {
            modalContext.close();
        }
    }

    private void jbtnExecuteActionPerformed(ActionEvent evt) {
        executeSearch();

        jLblTicketCount.setVisible(true);
        jLblReturnCount.setVisible(true);
        jLblReturnCount.setText(" Tickets found");
    }

    private void jListTicketsValueChanged(ListSelectionEvent evt) {
        selectedTicket = jListTickets.getSelectedValue();
        jcmdOK.setEnabled(selectedTicket != null);
    }

    private void jListTicketsMouseClicked(MouseEvent evt) {
        if (evt.getClickCount() == 2) {
            selectedTicket = jListTickets.getSelectedValue();
            if (modalContext != null) {
                modalContext.setResult(selectedTicket);
                modalContext.close();
            }
        }
    }

    private void jbtnResetActionPerformed(ActionEvent evt) {
        defaultValues();
    }

    private void btnDateStartActionPerformed(ActionEvent evt) {
        jLblTicketCount.setVisible(false);
        jLblReturnCount.setVisible(false);

        Date date;
        try {
            date = Formats.TIMESTAMP.parseValue(jTxtStartDate.getText());
        } catch (BasicException e) {
            date = null;
        }
        date = JCalendarPanel2.showCalendarTimeHours(this, date);
        if (date != null) {
            jTxtStartDate.setText(Formats.TIMESTAMP.formatValue(date));
        }
    }

    private void btnDateEndActionPerformed(ActionEvent evt) {
        jLblTicketCount.setVisible(false);
        jLblReturnCount.setVisible(false);

        Date date;
        try {
            date = Formats.TIMESTAMP.parseValue(jTxtEndDate.getText());
        } catch (BasicException e) {
            date = null;
        }
        date = JCalendarPanel2.showCalendarTimeHours(this, date);
        if (date != null) {
            jTxtEndDate.setText(Formats.TIMESTAMP.formatValue(date));
        }
    }

    private void btnCustomerActionPerformed(ActionEvent evt) {
        jLblTicketCount.setVisible(false);
        jLblReturnCount.setVisible(false);

        CustomerInfo customer = JCustomerFinderPanel.show(this, customerService);

        try {
            jtxtCustomer.setText(customer == null
                    ? null
                    : customerService.findCustomerInfoExtById(customer.getId()).toString());
        } catch (BasicException e) {
            MessageInf msg = new MessageInf(MessageInf.SGN_WARNING, AppLocal.getIntString("message.cannotfindcustomer"), e);
            msg.show(this);
        }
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

    public JList<FindTicketsInfo> getTicketList() {
        return jListTickets;
    }

    public JEditorIntegerPositive getTxtTicketID() {
        return jtxtTicketID;
    }

    public JComboBox<String> getComboTicket() {
        return jComboBoxTicket;
    }

    public JTextField getTxtStartDate() {
        return jTxtStartDate;
    }

    public JButton getBtnDateStart() {
        return btnDateStart;
    }

    public JTextField getTxtEndDate() {
        return jTxtEndDate;
    }

    public JButton getBtnDateEnd() {
        return btnDateEnd;
    }

    public JTextField getTxtCustomer() {
        return jtxtCustomer;
    }

    public JButton getBtnCustomer() {
        return btnCustomer;
    }

    public JComboBox<TaxCategoryInfo> getComboUser() {
        return jcboUser;
    }

    public JComboBox<Object> getComboMoney() {
        return jcboMoney;
    }

    public JEditorCurrency getTxtMoney() {
        return jtxtMoney;
    }

    public JEditorKeys getEditorKeys() {
        return m_jKeys;
    }

    public JLabel getLblTicketCount() {
        return jLblTicketCount;
    }

    public JLabel getLblReturnCount() {
        return jLblReturnCount;
    }

    public ListProvider<?> getListProvider() {
        return lpr;
    }

    public void setListProvider(ListProvider lpr) {
        this.lpr = lpr;
    }
}
