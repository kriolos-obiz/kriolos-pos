/*
 * Copyright (C) 2026 KriolOS
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.openbravo.pos.admin;

import com.openbravo.basic.AppLocal;
import com.openbravo.basic.BasicException;
import com.openbravo.pos.container.BeanFactoryApp;
import com.openbravo.pos.container.BeanFactoryException;
import com.openbravo.pos.panels.AppView;
import com.openbravo.pos.panels.JPanelView;
import com.openbravo.pos.spi.journal.JournalChainVerificationResult;
import com.openbravo.pos.spi.journal.JournalContext;
import com.openbravo.pos.spi.journal.JournalEntry;
import com.openbravo.pos.spi.journal.JournalEventType;
import com.openbravo.pos.spi.journal.JournalQuery;
import com.openbravo.pos.spi.journal.JournalService;
import com.openbravo.pos.spi.journal.JournalServiceRegistry;
import com.openbravo.pos.spi.journal.NoOpJournalService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.Serial;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;

/**
 * Read-only Swing forensic viewer for the append-only Audit Journal (GitHub Issue #86).
 * <p>
 * Resolves {@link JournalService} via {@link JournalServiceRegistry}: when journaling is disabled
 * or no {@code JournalProvider} is installed, displays a clean disabled notice with zero errors.
 */
public class AuditJournalPanel extends JPanel implements JPanelView, BeanFactoryApp {

    @Serial
    private static final long serialVersionUID = 1L;

    private JournalService journalService = NoOpJournalService.INSTANCE;

    private JComboBox<String> cmbEventType;
    private JTextField txtUserId;
    private JTextField txtTerminalId;
    private JTextField txtEntityId;
    private JButton btnSearch;
    private JButton btnVerifyChain;
    private JTable journalTable;
    private JournalTableModel tableModel;
    private JTextArea txtPayloadInspector;
    private JLabel lblStatus;

    public AuditJournalPanel() {
        initComponents();
        anchorUrns();
    }

    /**
     * Headless / dependency-injected constructor for programmatic initialization and unit tests.
     */
    public AuditJournalPanel(JournalService journalService) {
        this();
        this.journalService = journalService == null ? NoOpJournalService.INSTANCE : journalService;
    }

    @Override
    public void init(AppView app) throws BeanFactoryException {
        if (this.journalService == NoOpJournalService.INSTANCE && app != null) {
            boolean enabled = !"false".equalsIgnoreCase(
                    app.getProperties().getProperty("journal.enabled"));
            JournalContext ctx = enabled
                    ? JournalContext.enabledWith(JournalContext.ATTR_SESSION, app.getSession())
                    : JournalContext.disabled();
            this.journalService = JournalServiceRegistry.resolve(ctx);
        }
    }

    @Override
    public Object getBean() {
        return this;
    }

    @Override
    public String getTitle() {
        return AppLocal.getIntString("Menu.AuditJournal");
    }

    @Override
    public void activate() throws BasicException {
        performSearch();
    }

    @Override
    public boolean deactivate() {
        return true;
    }

    @Override
    public JComponent getComponent() {
        return this;
    }

    private void initComponents() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        // Filter bar
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        List<String> types = new ArrayList<>();
        types.add("");
        for (JournalEventType t : JournalEventType.values()) {
            types.add(t.code());
        }
        cmbEventType = new JComboBox<>(types.toArray(String[]::new));
        cmbEventType.setEditable(true);
        txtUserId = new JTextField(10);
        txtTerminalId = new JTextField(10);
        txtEntityId = new JTextField(12);
        btnSearch = new JButton(AppLocal.getIntString("auditjournal.btn.search"));
        btnVerifyChain = new JButton(AppLocal.getIntString("auditjournal.btn.verify"));

        filterBar.add(new JLabel(AppLocal.getIntString("auditjournal.label.eventtype")));
        filterBar.add(cmbEventType);
        filterBar.add(new JLabel(AppLocal.getIntString("auditjournal.label.user")));
        filterBar.add(txtUserId);
        filterBar.add(new JLabel(AppLocal.getIntString("auditjournal.label.terminal")));
        filterBar.add(txtTerminalId);
        filterBar.add(new JLabel(AppLocal.getIntString("auditjournal.label.entity")));
        filterBar.add(txtEntityId);
        filterBar.add(btnSearch);
        filterBar.add(btnVerifyChain);
        add(filterBar, BorderLayout.NORTH);

        // Read-only event table
        tableModel = new JournalTableModel();
        journalTable = new JTable(tableModel);
        journalTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        journalTable.setAutoCreateRowSorter(true);
        journalTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onRowSelected();
            }
        });

        // JSON payload & hash inspector
        txtPayloadInspector = new JTextArea(6, 40);
        txtPayloadInspector.setEditable(false);
        txtPayloadInspector.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane inspectorScroll = new JScrollPane(txtPayloadInspector);
        inspectorScroll.setBorder(BorderFactory.createTitledBorder(
                AppLocal.getIntString("auditjournal.panel.payload")));

        JSplitPane splitPane = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(journalTable),
                inspectorScroll);
        splitPane.setResizeWeight(0.72);
        add(splitPane, BorderLayout.CENTER);

        // Status bar
        lblStatus = new JLabel(" ");
        lblStatus.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
        add(lblStatus, BorderLayout.SOUTH);

        btnSearch.addActionListener(e -> performSearch());
        btnVerifyChain.addActionListener(e -> performVerifyChain());
    }

    private void anchorUrns() {
        setName("kriolos:admin:audit-journal:panel");
        journalTable.setName("kriolos:admin:audit-journal:table");
        cmbEventType.setName("kriolos:admin:audit-journal:filter-event-type");
        txtUserId.setName("kriolos:admin:audit-journal:filter-user");
        txtTerminalId.setName("kriolos:admin:audit-journal:filter-terminal");
        txtEntityId.setName("kriolos:admin:audit-journal:filter-entity");
        btnSearch.setName("kriolos:admin:audit-journal:btn-search");
        btnVerifyChain.setName("kriolos:admin:audit-journal:btn-verify");
        txtPayloadInspector.setName("kriolos:admin:audit-journal:payload-inspector");
        lblStatus.setName("kriolos:admin:audit-journal:status-label");
    }

    public void performSearch() {
        if (!journalService.isEnabled()) {
            tableModel.setRows(List.of());
            txtPayloadInspector.setText("");
            lblStatus.setText(AppLocal.getIntString("auditjournal.msg.disabled"));
            return;
        }
        String eventType = cmbEventType.getSelectedItem() == null
                ? null : String.valueOf(cmbEventType.getSelectedItem()).trim();
        JournalQuery query = new JournalQuery(
                (eventType == null || eventType.isBlank()) ? null : eventType,
                blankToNull(txtUserId.getText()),
                blankToNull(txtTerminalId.getText()),
                null,
                blankToNull(txtEntityId.getText()),
                null,
                null,
                JournalQuery.DEFAULT_LIMIT);
        List<JournalEntry> rows = journalService.queryEvents(query);
        tableModel.setRows(rows);
        if (!rows.isEmpty()) {
            journalTable.setRowSelectionInterval(0, 0);
        } else {
            txtPayloadInspector.setText("");
        }
        lblStatus.setText(AppLocal.getIntString("auditjournal.msg.loaded") + ": " + rows.size());
    }

    public JournalChainVerificationResult performVerifyChain() {
        if (!journalService.isEnabled()) {
            lblStatus.setText(AppLocal.getIntString("auditjournal.msg.disabled"));
            return JournalChainVerificationResult.ok(0L);
        }
        JournalChainVerificationResult result = journalService.verifyChain();
        if (result.valid()) {
            lblStatus.setText(AppLocal.getIntString("auditjournal.msg.chainok")
                    + " (" + result.entriesChecked() + ")");
        } else {
            lblStatus.setText(AppLocal.getIntString("auditjournal.msg.chainbroken")
                    + ": " + result.firstBrokenEventId() + " - " + result.message());
        }
        return result;
    }

    private void onRowSelected() {
        int viewRow = journalTable.getSelectedRow();
        if (viewRow < 0) {
            txtPayloadInspector.setText("");
            return;
        }
        JournalEntry entry = tableModel.getRow(journalTable.convertRowIndexToModel(viewRow));
        txtPayloadInspector.setText(
                "eventId:   " + entry.eventId() + "\n"
                        + "prevHash:  " + entry.prevHash() + "\n"
                        + "entryHash: " + entry.entryHash() + "\n"
                        + "payload:   " + entry.payloadJson());
    }

    private static String blankToNull(String text) {
        return (text == null || text.isBlank()) ? null : text.trim();
    }

    // Package-private accessors for headless EDT unit tests
    JTable getJournalTable() {
        return journalTable;
    }

    JComboBox<String> getEventTypeFilter() {
        return cmbEventType;
    }

    String getPayloadInspectorText() {
        return txtPayloadInspector.getText();
    }

    String getStatusText() {
        return lblStatus.getText();
    }

    private static final class JournalTableModel extends AbstractTableModel {
        @Serial
        private static final long serialVersionUID = 1L;

        private final List<JournalEntry> rows = new ArrayList<>();
        private final String[] columns = {
                AppLocal.getIntString("auditjournal.col.time"),
                AppLocal.getIntString("auditjournal.col.eventtype"),
                AppLocal.getIntString("auditjournal.col.user"),
                AppLocal.getIntString("auditjournal.col.terminal"),
                AppLocal.getIntString("auditjournal.col.store"),
                AppLocal.getIntString("auditjournal.col.entity"),
                AppLocal.getIntString("auditjournal.col.hash")
        };

        void setRows(List<JournalEntry> data) {
            rows.clear();
            rows.addAll(data);
            fireTableDataChanged();
        }

        JournalEntry getRow(int idx) {
            return rows.get(idx);
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int col) {
            return columns[col];
        }

        @Override
        public Object getValueAt(int row, int col) {
            JournalEntry e = rows.get(row);
            return switch (col) {
                case 0 -> e.occurredAt().toString();
                case 1 -> e.eventType();
                case 2 -> e.userId();
                case 3 -> e.terminalId();
                case 4 -> e.storeId();
                case 5 -> e.entityId() == null ? "" : e.entityId();
                case 6 -> e.entryHash().length() > 12 ? e.entryHash().substring(0, 12) + "..." : e.entryHash();
                default -> "";
            };
        }
    }
}
