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
import com.openbravo.pos.docseries.BootstrapLocaleSeriesCommand;
import com.openbravo.pos.docseries.CreateDocumentSeriesCommand;
import com.openbravo.pos.docseries.DataLogicDocumentSeries;
import com.openbravo.pos.docseries.DocumentSeriesFormatter;
import com.openbravo.pos.docseries.DocumentSeriesInfo;
import com.openbravo.pos.docseries.DocumentSeriesService;
import com.openbravo.pos.docseries.DocumentType;
import com.openbravo.pos.docseries.RegisterDocumentSeriesCommand;
import com.openbravo.pos.docseries.RegistrationStatus;
import com.openbravo.pos.docseries.ResetPolicy;
import com.openbravo.pos.docseries.UpdateDocumentSeriesCommand;
import com.openbravo.pos.panels.AppView;
import com.openbravo.pos.panels.JPanelView;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.Serial;
import java.time.Instant;
import java.time.Year;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;

/**
 * Programmatic Swing administration panel for managing Document Number Series (GitHub Issue #87).
 * <p>
 * Supports locale-based bootstrapping ({@code pt-PT}, {@code pt-CV}, {@code default}),
 * live format preview, fiscal certification code registration (AT ATCUD / DNRE LED),
 * one-click {@code active = false} deactivation, and post-use structural immutability locking.
 */
public class DocumentSeriesPanel extends JPanel implements JPanelView, BeanFactoryApp {

    @Serial
    private static final long serialVersionUID = 1L;

    private DocumentSeriesService seriesService;
    private DocumentSeriesInfo selectedSeries;

    private SeriesTableModel tableModel;
    private JTable seriesTable;

    // Toolbar controls
    private JComboBox<String> cmbBootstrapLocale;
    private JTextField txtBootstrapYear;
    private JButton btnBootstrap;
    private JButton btnNew;
    private JButton btnSave;
    private JButton btnToggleActive;
    private JButton btnRegister;
    private JButton btnDelete;
    private JButton btnRefresh;

    // Detail form fields
    private JComboBox<String> cmbDocType;
    private JTextField txtCode;
    private JTextField txtName;
    private JTextField txtStoreId;
    private JTextField txtTerminalId;
    private JTextField txtLocaleCode;
    private JTextField txtPrefixTemplate;
    private JTextField txtSuffixTemplate;
    private JTextField txtSeparator;
    private JTextField txtPaddingDigits;
    private JTextField txtStartNumber;
    private JTextField txtEndNumber;
    private JTextField txtIncrementBy;
    private JComboBox<ResetPolicy> cmbResetPolicy;
    private JTextField txtFiscalCode;
    private JLabel lblRegistrationStatus;
    private JCheckBox chkGapless;
    private JCheckBox chkCryptoHash;
    private JCheckBox chkActive;
    private JLabel lblPreviewValue;
    private JButton btnPreview;
    private JLabel lblStatus;

    public DocumentSeriesPanel() {
        initComponents();
        anchorUrns();
    }

    /**
     * Headless / dependency-injected constructor for programmatic initialization and unit testing.
     */
    public DocumentSeriesPanel(DocumentSeriesService seriesService) {
        this();
        this.seriesService = seriesService;
    }

    @Override
    public void init(AppView app) throws BeanFactoryException {
        if (this.seriesService == null) {
            DocumentSeriesService bean = app.getBean(DocumentSeriesService.class);
            this.seriesService = bean != null ? bean : new DataLogicDocumentSeries(app.getSession());
        }
    }

    @Override
    public Object getBean() {
        return this;
    }

    @Override
    public String getTitle() {
        return AppLocal.getIntString("Menu.DocumentSeries");
    }

    @Override
    public void activate() throws BasicException {
        reloadSeries();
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

        // Top toolbar
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        cmbBootstrapLocale = new JComboBox<>(new String[]{"pt-PT", "pt-CV", "default"});
        txtBootstrapYear = new JTextField(String.valueOf(Year.now().getValue()), 5);
        btnBootstrap = new JButton(AppLocal.getIntString("docseries.btn.bootstrap"));
        btnNew = new JButton(AppLocal.getIntString("docseries.btn.new"));
        btnSave = new JButton(AppLocal.getIntString("docseries.btn.save"));
        btnToggleActive = new JButton(AppLocal.getIntString("docseries.btn.deactivate"));
        btnRegister = new JButton(AppLocal.getIntString("docseries.btn.register"));
        btnDelete = new JButton(AppLocal.getIntString("docseries.btn.delete"));
        btnRefresh = new JButton(AppLocal.getIntString("docseries.btn.refresh"));

        toolbar.add(new JLabel(AppLocal.getIntString("docseries.label.locale")));
        toolbar.add(cmbBootstrapLocale);
        toolbar.add(txtBootstrapYear);
        toolbar.add(btnBootstrap);
        toolbar.add(btnNew);
        toolbar.add(btnSave);
        toolbar.add(btnToggleActive);
        toolbar.add(btnRegister);
        toolbar.add(btnDelete);
        toolbar.add(btnRefresh);
        add(toolbar, BorderLayout.NORTH);

        // Master table
        tableModel = new SeriesTableModel();
        seriesTable = new JTable(tableModel);
        seriesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        seriesTable.setAutoCreateRowSorter(true);
        seriesTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onRowSelected();
            }
        });

        // Detail form
        JPanel formPanel = buildFormPanel();

        JSplitPane splitPane = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                new JScrollPane(seriesTable),
                new JScrollPane(formPanel));
        splitPane.setResizeWeight(0.55);
        add(splitPane, BorderLayout.CENTER);

        // Status bar
        lblStatus = new JLabel(" ");
        lblStatus.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
        add(lblStatus, BorderLayout.SOUTH);

        // Action listeners
        btnBootstrap.addActionListener(e -> performBootstrap());
        btnNew.addActionListener(e -> clearFormForNew());
        btnSave.addActionListener(e -> performSave());
        btnToggleActive.addActionListener(e -> performToggleActive());
        btnRegister.addActionListener(e -> performRegisterPrompt());
        btnDelete.addActionListener(e -> performDelete());
        btnRefresh.addActionListener(e -> safeReload());
        btnPreview.addActionListener(e -> updatePreview());

        clearFormForNew();
    }

    private JPanel buildFormPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder(AppLocal.getIntString("docseries.panel.details")));

        String[] docTypes = Arrays.stream(DocumentType.values()).map(DocumentType::code).toArray(String[]::new);
        cmbDocType = new JComboBox<>(docTypes);
        cmbDocType.setEditable(true);
        txtCode = new JTextField(14);
        txtName = new JTextField(20);
        txtStoreId = new JTextField(DocumentSeriesInfo.ALL_STORES, 14);
        txtTerminalId = new JTextField(DocumentSeriesInfo.ALL_TERMINALS, 14);
        txtLocaleCode = new JTextField(DocumentSeriesInfo.DEFAULT_LOCALE, 10);
        txtPrefixTemplate = new JTextField("{DOC_CODE}/{YEAR}/", 18);
        txtSuffixTemplate = new JTextField("", 14);
        txtSeparator = new JTextField("/", 4);
        txtPaddingDigits = new JTextField("6", 4);
        txtStartNumber = new JTextField("1", 8);
        txtEndNumber = new JTextField("", 8);
        txtIncrementBy = new JTextField("1", 4);
        cmbResetPolicy = new JComboBox<>(ResetPolicy.values());
        txtFiscalCode = new JTextField(16);
        lblRegistrationStatus = new JLabel(RegistrationStatus.NOT_REQUIRED.name());
        chkGapless = new JCheckBox(AppLocal.getIntString("docseries.label.gapless"), true);
        chkCryptoHash = new JCheckBox(AppLocal.getIntString("docseries.label.cryptohash"), false);
        chkActive = new JCheckBox(AppLocal.getIntString("docseries.label.active"), true);
        lblPreviewValue = new JLabel("-");
        lblPreviewValue.setFont(lblPreviewValue.getFont().deriveFont(Font.BOLD));
        btnPreview = new JButton(AppLocal.getIntString("docseries.btn.preview"));

        int row = 0;
        addField(panel, row++, "docseries.label.doctype", cmbDocType);
        addField(panel, row++, "docseries.label.code", txtCode);
        addField(panel, row++, "docseries.label.name", txtName);
        addField(panel, row++, "docseries.label.store", txtStoreId);
        addField(panel, row++, "docseries.label.terminal", txtTerminalId);
        addField(panel, row++, "docseries.label.locale", txtLocaleCode);
        addField(panel, row++, "docseries.label.prefix", txtPrefixTemplate);
        addField(panel, row++, "docseries.label.suffix", txtSuffixTemplate);
        addField(panel, row++, "docseries.label.separator", txtSeparator);
        addField(panel, row++, "docseries.label.padding", txtPaddingDigits);
        addField(panel, row++, "docseries.label.startnumber", txtStartNumber);
        addField(panel, row++, "docseries.label.endnumber", txtEndNumber);
        addField(panel, row++, "docseries.label.increment", txtIncrementBy);
        addField(panel, row++, "docseries.label.resetpolicy", cmbResetPolicy);
        addField(panel, row++, "docseries.label.fiscalcode", txtFiscalCode);
        addField(panel, row++, "docseries.label.regstatus", lblRegistrationStatus);

        JPanel flagsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        flagsPanel.add(chkGapless);
        flagsPanel.add(chkCryptoHash);
        flagsPanel.add(chkActive);
        GridBagConstraints gbcFlags = new GridBagConstraints();
        gbcFlags.gridx = 0;
        gbcFlags.gridy = row++;
        gbcFlags.gridwidth = 2;
        gbcFlags.anchor = GridBagConstraints.WEST;
        gbcFlags.insets = new Insets(4, 4, 4, 4);
        panel.add(flagsPanel, gbcFlags);

        JPanel previewPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        previewPanel.add(btnPreview);
        previewPanel.add(lblPreviewValue);
        GridBagConstraints gbcPrev = new GridBagConstraints();
        gbcPrev.gridx = 0;
        gbcPrev.gridy = row;
        gbcPrev.gridwidth = 2;
        gbcPrev.anchor = GridBagConstraints.WEST;
        gbcPrev.insets = new Insets(6, 4, 4, 4);
        panel.add(previewPanel, gbcPrev);

        return panel;
    }

    private static void addField(JPanel panel, int row, String labelKey, JComponent field) {
        GridBagConstraints gbcLabel = new GridBagConstraints();
        gbcLabel.gridx = 0;
        gbcLabel.gridy = row;
        gbcLabel.anchor = GridBagConstraints.WEST;
        gbcLabel.insets = new Insets(3, 4, 3, 8);
        panel.add(new JLabel(AppLocal.getIntString(labelKey)), gbcLabel);

        GridBagConstraints gbcField = new GridBagConstraints();
        gbcField.gridx = 1;
        gbcField.gridy = row;
        gbcField.fill = GridBagConstraints.HORIZONTAL;
        gbcField.weightx = 1.0;
        gbcField.insets = new Insets(3, 4, 3, 4);
        panel.add(field, gbcField);
    }

    private void anchorUrns() {
        setName("kriolos:admin:doc-series:panel");
        seriesTable.setName("kriolos:admin:doc-series:table");
        cmbBootstrapLocale.setName("kriolos:admin:doc-series:bootstrap-locale");
        txtBootstrapYear.setName("kriolos:admin:doc-series:bootstrap-year");
        btnBootstrap.setName("kriolos:admin:doc-series:btn-bootstrap");
        btnNew.setName("kriolos:admin:doc-series:btn-new");
        btnSave.setName("kriolos:admin:doc-series:btn-save");
        btnToggleActive.setName("kriolos:admin:doc-series:btn-toggle-active");
        btnRegister.setName("kriolos:admin:doc-series:btn-register");
        btnDelete.setName("kriolos:admin:doc-series:btn-delete");
        btnRefresh.setName("kriolos:admin:doc-series:btn-refresh");
        btnPreview.setName("kriolos:admin:doc-series:btn-preview");
        lblPreviewValue.setName("kriolos:admin:doc-series:preview-label");
        lblStatus.setName("kriolos:admin:doc-series:status-label");
    }

    public void reloadSeries() throws BasicException {
        if (seriesService == null) {
            return;
        }
        List<DocumentSeriesInfo> list = seriesService.listAll();
        tableModel.setRows(list);
        if (!list.isEmpty()) {
            seriesTable.setRowSelectionInterval(0, 0);
        } else {
            clearFormForNew();
        }
    }

    private void safeReload() {
        try {
            reloadSeries();
        } catch (BasicException ex) {
            setStatusError(ex.getMessage());
        }
    }

    private void onRowSelected() {
        int viewRow = seriesTable.getSelectedRow();
        if (viewRow < 0) {
            return;
        }
        int modelRow = seriesTable.convertRowIndexToModel(viewRow);
        DocumentSeriesInfo info = tableModel.getRow(modelRow);
        populateForm(info);
    }

    private void populateForm(DocumentSeriesInfo info) {
        this.selectedSeries = info;
        cmbDocType.setSelectedItem(info.docType());
        txtCode.setText(info.code());
        txtName.setText(info.name());
        txtStoreId.setText(info.storeId());
        txtTerminalId.setText(info.terminalId());
        txtLocaleCode.setText(info.localeCode());
        txtPrefixTemplate.setText(info.prefixTemplate() == null ? "" : info.prefixTemplate());
        txtSuffixTemplate.setText(info.suffixTemplate() == null ? "" : info.suffixTemplate());
        txtSeparator.setText(info.separatorChar());
        txtPaddingDigits.setText(String.valueOf(info.paddingDigits()));
        txtStartNumber.setText(String.valueOf(info.startNumber()));
        txtEndNumber.setText(info.endNumber() == null ? "" : String.valueOf(info.endNumber()));
        txtIncrementBy.setText(String.valueOf(info.incrementBy()));
        cmbResetPolicy.setSelectedItem(info.resetPolicy());
        txtFiscalCode.setText(info.fiscalCertificationCode() == null ? "" : info.fiscalCertificationCode());
        lblRegistrationStatus.setText(info.registrationStatus().name());
        chkGapless.setSelected(info.gaplessMandatory());
        chkCryptoHash.setSelected(info.requiresCryptoHash());
        chkActive.setSelected(info.active());

        boolean editableStructure = !info.isUsed();
        setStructuralFieldsEnabled(editableStructure);
        btnDelete.setEnabled(editableStructure);
        btnToggleActive.setEnabled(true);
        btnRegister.setEnabled(true);
        btnToggleActive.setText(AppLocal.getIntString(
                info.active() ? "docseries.btn.deactivate" : "docseries.btn.activate"));
        updatePreview();
    }

    public void clearFormForNew() {
        this.selectedSeries = null;
        seriesTable.clearSelection();
        cmbDocType.setSelectedItem(DocumentType.SALE_INVOICE.code());
        txtCode.setText(Year.now().getValue() + "A");
        txtName.setText("");
        txtStoreId.setText(DocumentSeriesInfo.ALL_STORES);
        txtTerminalId.setText(DocumentSeriesInfo.ALL_TERMINALS);
        txtLocaleCode.setText(DocumentSeriesInfo.DEFAULT_LOCALE);
        txtPrefixTemplate.setText("{DOC_CODE}/{YEAR}/");
        txtSuffixTemplate.setText("");
        txtSeparator.setText("/");
        txtPaddingDigits.setText("6");
        txtStartNumber.setText("1");
        txtEndNumber.setText("");
        txtIncrementBy.setText("1");
        cmbResetPolicy.setSelectedItem(ResetPolicy.NEVER);
        txtFiscalCode.setText("");
        lblRegistrationStatus.setText(RegistrationStatus.NOT_REQUIRED.name());
        chkGapless.setSelected(true);
        chkCryptoHash.setSelected(false);
        chkActive.setSelected(true);
        setStructuralFieldsEnabled(true);
        btnDelete.setEnabled(false);
        btnToggleActive.setEnabled(false);
        btnRegister.setEnabled(false);
        updatePreview();
    }

    private void setStructuralFieldsEnabled(boolean enabled) {
        cmbDocType.setEnabled(enabled);
        txtCode.setEnabled(enabled);
        txtStoreId.setEnabled(enabled);
        txtTerminalId.setEnabled(enabled);
        txtLocaleCode.setEnabled(enabled);
        txtPrefixTemplate.setEnabled(enabled);
        txtSuffixTemplate.setEnabled(enabled);
        txtSeparator.setEnabled(enabled);
        txtPaddingDigits.setEnabled(enabled);
        txtStartNumber.setEnabled(enabled);
        txtIncrementBy.setEnabled(enabled);
        cmbResetPolicy.setEnabled(enabled);
        chkGapless.setEnabled(enabled);
        chkCryptoHash.setEnabled(enabled);
    }

    public void performBootstrap() {
        if (seriesService == null) {
            return;
        }
        try {
            String locale = String.valueOf(cmbBootstrapLocale.getSelectedItem());
            int year = Integer.parseInt(txtBootstrapYear.getText().trim());
            List<DocumentSeriesInfo> created = seriesService.bootstrapLocale(
                    new BootstrapLocaleSeriesCommand(
                            locale,
                            DocumentSeriesInfo.DEFAULT_COMPANY,
                            DocumentSeriesInfo.ALL_STORES,
                            DocumentSeriesInfo.ALL_TERMINALS,
                            year));
            reloadSeries();
            lblStatus.setText(AppLocal.getIntString("docseries.msg.bootstrapped") + ": " + created.size());
        } catch (Exception ex) {
            setStatusError(ex.getMessage());
        }
    }

    public void performSave() {
        if (seriesService == null) {
            return;
        }
        try {
            Long endNumber = txtEndNumber.getText().isBlank() ? null : Long.parseLong(txtEndNumber.getText().trim());
            if (selectedSeries == null) {
                String docType = String.valueOf(cmbDocType.getSelectedItem()).trim();
                String fiscalCode = txtFiscalCode.getText().isBlank() ? null : txtFiscalCode.getText().trim();
                RegistrationStatus regStatus = fiscalCode != null
                        ? RegistrationStatus.REGISTERED
                        : RegistrationStatus.NOT_REQUIRED;
                seriesService.create(new CreateDocumentSeriesCommand(
                        null,
                        DocumentSeriesInfo.DEFAULT_COMPANY,
                        txtStoreId.getText().trim(),
                        txtTerminalId.getText().trim(),
                        txtLocaleCode.getText().trim(),
                        docType,
                        txtCode.getText().trim(),
                        txtName.getText().trim(),
                        txtPrefixTemplate.getText().isBlank() ? null : txtPrefixTemplate.getText(),
                        txtSuffixTemplate.getText().isBlank() ? null : txtSuffixTemplate.getText(),
                        txtSeparator.getText(),
                        Integer.parseInt(txtPaddingDigits.getText().trim()),
                        Long.parseLong(txtStartNumber.getText().trim()),
                        endNumber,
                        Integer.parseInt(txtIncrementBy.getText().trim()),
                        (ResetPolicy) cmbResetPolicy.getSelectedItem(),
                        fiscalCode,
                        regStatus,
                        chkGapless.isSelected(),
                        chkCryptoHash.isSelected(),
                        null,
                        null,
                        chkActive.isSelected()));
            } else if (selectedSeries.isUsed()) {
                seriesService.update(new UpdateDocumentSeriesCommand(
                        selectedSeries.id(),
                        txtName.getText().trim(),
                        null, null, null, null, null,
                        endNumber,
                        null, null, null, null,
                        chkActive.isSelected()));
            } else {
                seriesService.update(new UpdateDocumentSeriesCommand(
                        selectedSeries.id(),
                        txtName.getText().trim(),
                        txtPrefixTemplate.getText().isBlank() ? null : txtPrefixTemplate.getText(),
                        txtSuffixTemplate.getText().isBlank() ? null : txtSuffixTemplate.getText(),
                        txtSeparator.getText(),
                        Integer.parseInt(txtPaddingDigits.getText().trim()),
                        Long.parseLong(txtStartNumber.getText().trim()),
                        endNumber,
                        Integer.parseInt(txtIncrementBy.getText().trim()),
                        (ResetPolicy) cmbResetPolicy.getSelectedItem(),
                        null,
                        null,
                        chkActive.isSelected()));
            }
            reloadSeries();
            lblStatus.setText(AppLocal.getIntString("docseries.msg.saved"));
        } catch (Exception ex) {
            setStatusError(ex.getMessage());
        }
    }

    public void performToggleActive() {
        if (seriesService == null || selectedSeries == null) {
            return;
        }
        try {
            DocumentSeriesInfo updated = selectedSeries.active()
                    ? seriesService.deactivate(selectedSeries.id())
                    : seriesService.activate(selectedSeries.id());
            reloadSeries();
            selectById(updated.id());
            lblStatus.setText(AppLocal.getIntString(
                    updated.active() ? "docseries.msg.activated" : "docseries.msg.deactivated"));
        } catch (BasicException ex) {
            setStatusError(ex.getMessage());
        }
    }

    private void performRegisterPrompt() {
        if (selectedSeries == null) {
            return;
        }
        String code = JOptionPane.showInputDialog(
                this,
                AppLocal.getIntString("docseries.prompt.fiscalcode"),
                txtFiscalCode.getText());
        if (code != null && !code.isBlank()) {
            registerFiscalCode(code);
        }
    }

    public void registerFiscalCode(String certificationCode) {
        if (seriesService == null || selectedSeries == null) {
            return;
        }
        try {
            DocumentSeriesInfo updated = seriesService.registerManually(new RegisterDocumentSeriesCommand(
                    selectedSeries.id(),
                    certificationCode,
                    RegistrationStatus.REGISTERED,
                    Instant.now()));
            reloadSeries();
            selectById(updated.id());
            lblStatus.setText(AppLocal.getIntString("docseries.msg.registered"));
        } catch (Exception ex) {
            setStatusError(ex.getMessage());
        }
    }

    public void performDelete() {
        if (seriesService == null || selectedSeries == null) {
            return;
        }
        try {
            seriesService.delete(selectedSeries.id());
            reloadSeries();
            lblStatus.setText(AppLocal.getIntString("docseries.msg.deleted"));
        } catch (BasicException ex) {
            setStatusError(ex.getMessage());
        }
    }

    public void updatePreview() {
        try {
            String docType = String.valueOf(cmbDocType.getSelectedItem());
            String code = txtCode.getText().isBlank() ? "2026A" : txtCode.getText().trim();
            int pad = Integer.parseInt(txtPaddingDigits.getText().trim());
            long start = Long.parseLong(txtStartNumber.getText().trim());
            long seq = (selectedSeries != null && selectedSeries.currentIndex() > 0)
                    ? selectedSeries.currentIndex() + selectedSeries.incrementBy()
                    : start;
            DocumentSeriesInfo previewModel = new DocumentSeriesInfo(
                    "preview",
                    DocumentSeriesInfo.DEFAULT_COMPANY,
                    txtStoreId.getText(),
                    txtTerminalId.getText(),
                    txtLocaleCode.getText(),
                    docType,
                    code,
                    "Preview",
                    txtPrefixTemplate.getText().isBlank() ? null : txtPrefixTemplate.getText(),
                    txtSuffixTemplate.getText().isBlank() ? null : txtSuffixTemplate.getText(),
                    txtSeparator.getText(),
                    pad,
                    start,
                    null,
                    0L,
                    1,
                    (ResetPolicy) cmbResetPolicy.getSelectedItem(),
                    null,
                    null,
                    RegistrationStatus.NOT_REQUIRED,
                    null,
                    true,
                    false,
                    null,
                    null,
                    true,
                    Instant.now(),
                    Instant.now());
            lblPreviewValue.setText(DocumentSeriesFormatter.formatNumber(
                    previewModel, seq, Instant.now(), ZoneId.systemDefault()));
        } catch (Exception ex) {
            lblPreviewValue.setText("-");
        }
    }

    private void selectById(String seriesId) {
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            if (tableModel.getRow(i).id().equals(seriesId)) {
                int viewRow = seriesTable.convertRowIndexToView(i);
                seriesTable.setRowSelectionInterval(viewRow, viewRow);
                return;
            }
        }
    }

    private void setStatusError(String message) {
        lblStatus.setText(message == null ? "Error" : message);
    }

    // Package-private accessors for headless EDT unit tests
    JTable getSeriesTable() {
        return seriesTable;
    }

    DocumentSeriesInfo getSelectedSeries() {
        return selectedSeries;
    }

    JComboBox<String> getBootstrapLocaleCombo() {
        return cmbBootstrapLocale;
    }

    JTextField getBootstrapYearField() {
        return txtBootstrapYear;
    }

    String getPreviewText() {
        return lblPreviewValue.getText();
    }

    JTextField getPrefixTemplateField() {
        return txtPrefixTemplate;
    }

    JButton getDeleteButton() {
        return btnDelete;
    }

    JButton getToggleActiveButton() {
        return btnToggleActive;
    }

    private static final class SeriesTableModel extends AbstractTableModel {
        @Serial
        private static final long serialVersionUID = 1L;

        private final List<DocumentSeriesInfo> rows = new ArrayList<>();
        private final String[] columns = {
                AppLocal.getIntString("docseries.col.doctype"),
                AppLocal.getIntString("docseries.col.code"),
                AppLocal.getIntString("docseries.col.name"),
                AppLocal.getIntString("docseries.col.scope"),
                AppLocal.getIntString("docseries.col.locale"),
                AppLocal.getIntString("docseries.col.index"),
                AppLocal.getIntString("docseries.col.registration"),
                AppLocal.getIntString("docseries.col.active")
        };

        void setRows(List<DocumentSeriesInfo> data) {
            rows.clear();
            rows.addAll(data);
            fireTableDataChanged();
        }

        DocumentSeriesInfo getRow(int rowIndex) {
            return rows.get(rowIndex);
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
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            DocumentSeriesInfo s = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> s.docType();
                case 1 -> s.code();
                case 2 -> s.name();
                case 3 -> s.storeId() + "/" + s.terminalId();
                case 4 -> s.localeCode();
                case 5 -> s.currentIndex();
                case 6 -> s.registrationStatus().name();
                case 7 -> s.active();
                default -> "";
            };
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            return switch (columnIndex) {
                case 5 -> Long.class;
                case 7 -> Boolean.class;
                default -> String.class;
            };
        }
    }
}
