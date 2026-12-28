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
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.Serial;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rsyntaxtextarea.SyntaxConstants;
import org.fife.ui.rtextarea.RTextScrollPane;

/**
 * Read-only Swing forensic viewer for the append-only Audit Journal (GitHub Issue #86),
 * styled with standard KriolOS POS typography ({@code Arial 14pt}), touch-sized controls,
 * and {@link RSyntaxTextArea} JSON inspection matching {@link RolesView}.
 */
public class AuditJournalPanel extends JPanel implements JPanelView, BeanFactoryApp {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final Font UI_FONT = new Font("Arial", Font.PLAIN, 14);
    private static final Font TABLE_FONT = new Font("Arial", Font.PLAIN, 13);

    private JournalService journalService = NoOpJournalService.INSTANCE;

    private JComboBox<String> cmbEventType;
    private JTextField txtUserId;
    private JTextField txtTerminalId;
    private JTextField txtEntityId;
    private JButton btnSearch;
    private JButton btnVerifyChain;
    private JTable journalTable;
    private JournalTableModel tableModel;
    private RSyntaxTextArea txtPayloadInspector;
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

        // Standard KriolOS touch filter bar
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        List<String> types = new ArrayList<>();
        types.add("");
        for (JournalEventType t : JournalEventType.values()) {
            types.add(t.code());
        }
        cmbEventType = new JComboBox<>(types.toArray(String[]::new));
        cmbEventType.setEditable(true);
        cmbEventType.setFont(UI_FONT);
        cmbEventType.setPreferredSize(new Dimension(210, 32));

        txtUserId = styledField(100);
        txtTerminalId = styledField(100);
        txtEntityId = styledField(130);

        btnSearch = touchButton("auditjournal.btn.search", "/com/openbravo/images/search24.png");
        btnVerifyChain = touchButton("auditjournal.btn.verify", "/com/openbravo/images/ok.png");

        filterBar.add(styledLabel("auditjournal.label.eventtype"));
        filterBar.add(cmbEventType);
        filterBar.add(styledLabel("auditjournal.label.user"));
        filterBar.add(txtUserId);
        filterBar.add(styledLabel("auditjournal.label.terminal"));
        filterBar.add(txtTerminalId);
        filterBar.add(styledLabel("auditjournal.label.entity"));
        filterBar.add(txtEntityId);
        filterBar.add(btnSearch);
        filterBar.add(btnVerifyChain);
        add(filterBar, BorderLayout.NORTH);

        // Touch-friendly read-only event table
        tableModel = new JournalTableModel();
        journalTable = new JTable(tableModel);
        journalTable.setFont(TABLE_FONT);
        journalTable.setRowHeight(28);
        journalTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 13));
        journalTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        journalTable.setAutoCreateRowSorter(true);
        journalTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onRowSelected();
            }
        });

        // Syntax-highlighted JSON payload & hash proof inspector (matching RolesView RSyntaxTextArea)
        txtPayloadInspector = new RSyntaxTextArea(7, 60);
        txtPayloadInspector.setEditable(false);
        txtPayloadInspector.setCodeFoldingEnabled(true);
        txtPayloadInspector.setSyntaxEditingStyle(SyntaxConstants.SYNTAX_STYLE_JSON);
        txtPayloadInspector.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        RTextScrollPane inspectorScroll = new RTextScrollPane(txtPayloadInspector);
        inspectorScroll.setBorder(BorderFactory.createTitledBorder(
                AppLocal.getIntString("auditjournal.panel.payload")));

        JSplitPane splitPane = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(journalTable),
                inspectorScroll);
        splitPane.setResizeWeight(0.68);
        add(splitPane, BorderLayout.CENTER);

        // Status bar
        lblStatus = new JLabel(" ");
        lblStatus.setFont(UI_FONT);
        lblStatus.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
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
                "{\n"
                        + "  \"eventId\": \"" + entry.eventId() + "\",\n"
                        + "  \"prevHash\": \"" + entry.prevHash() + "\",\n"
                        + "  \"entryHash\": \"" + entry.entryHash() + "\",\n"
                        + "  \"payload\": " + entry.payloadJson() + "\n"
                        + "}");
        txtPayloadInspector.setCaretPosition(0);
    }

    private static JLabel styledLabel(String key) {
        JLabel lbl = new JLabel(AppLocal.getIntString(key));
        lbl.setFont(UI_FONT);
        return lbl;
    }

    private static JTextField styledField(int width) {
        JTextField tf = new JTextField();
        tf.setFont(UI_FONT);
        tf.setPreferredSize(new Dimension(width, 32));
        return tf;
    }

    private JButton touchButton(String i18nKey, String iconPath) {
        JButton btn = new JButton(AppLocal.getIntString(i18nKey));
        btn.setFont(UI_FONT);
        btn.setFocusPainted(false);
        var url = getClass().getResource(iconPath);
        if (url != null) {
            btn.setIcon(new ImageIcon(url));
        }
        btn.setPreferredSize(new Dimension(btn.getPreferredSize().width + 16, 40));
        return btn;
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
