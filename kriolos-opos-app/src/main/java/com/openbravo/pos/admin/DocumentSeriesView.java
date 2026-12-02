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
import com.openbravo.data.user.DirtyManager;
import com.openbravo.data.user.EditorRecord;
import com.openbravo.pos.docseries.DocumentSeriesFormatter;
import com.openbravo.pos.docseries.DocumentSeriesInfo;
import com.openbravo.pos.docseries.DocumentType;
import com.openbravo.pos.docseries.RegistrationStatus;
import com.openbravo.pos.docseries.ResetPolicy;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.Serial;
import java.time.Instant;
import java.time.Year;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.UUID;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;

/**
 * Standard KriolOS {@link EditorRecord} view for {@link DocumentSeriesInfo}, matching
 * Maintenance screen typography ({@code Arial 14pt}), 30px input heights, {@link DirtyManager}
 * integration, tabbed layout, live format preview, and post-use structural locking.
 */
public final class DocumentSeriesView extends JPanel implements EditorRecord<DocumentSeriesInfo> {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final Font UI_FONT = new Font("Arial", Font.PLAIN, 14);
    private static final Font UI_FONT_BOLD = new Font("Arial", Font.BOLD, 14);
    private static final Dimension LABEL_SIZE = new Dimension(170, 30);
    private static final Dimension FIELD_SIZE = new Dimension(240, 30);

    private final DirtyManager dirty;
    private DocumentSeriesInfo currentValue;
    private String currentId;

    private JComboBox<String> cmbDocType;
    private JTextField txtCode;
    private JTextField txtName;
    private JTextField txtPrefixTemplate;
    private JTextField txtSuffixTemplate;
    private JTextField txtSeparator;
    private JTextField txtPaddingDigits;
    private JTextField txtStartNumber;
    private JTextField txtEndNumber;
    private JTextField txtIncrementBy;
    private JComboBox<ResetPolicy> cmbResetPolicy;
    private JTextField txtStoreId;
    private JTextField txtTerminalId;
    private JTextField txtLocaleCode;
    private JTextField txtFiscalCode;
    private JLabel lblRegistrationStatus;
    private JLabel lblCurrentIndex;
    private JCheckBox chkGapless;
    private JCheckBox chkCryptoHash;
    private JCheckBox chkActive;
    private JButton btnPreview;
    private JLabel lblPreviewValue;

    public DocumentSeriesView(DirtyManager dirty) {
        this.dirty = dirty;
        initComponents();
        attachDirtyListeners();
        anchorUrns();
        writeValueEOF();
    }

    private void initComponents() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        String[] docTypes = Arrays.stream(DocumentType.values()).map(DocumentType::code).toArray(String[]::new);
        cmbDocType = styledCombo(new JComboBox<>(docTypes));
        cmbDocType.setEditable(true);
        txtCode = styledField(14);
        txtName = styledField(22);
        txtPrefixTemplate = styledField(20);
        txtSuffixTemplate = styledField(16);
        txtSeparator = styledField(4);
        txtPaddingDigits = styledField(6);
        txtStartNumber = styledField(10);
        txtEndNumber = styledField(10);
        txtIncrementBy = styledField(6);
        cmbResetPolicy = styledCombo(new JComboBox<>(ResetPolicy.values()));

        txtStoreId = styledField(16);
        txtTerminalId = styledField(16);
        txtLocaleCode = styledField(12);
        txtFiscalCode = styledField(18);
        lblRegistrationStatus = styledValueLabel("-");
        lblCurrentIndex = styledValueLabel("0");

        chkGapless = styledCheckBox("docseries.label.gapless", true);
        chkCryptoHash = styledCheckBox("docseries.label.cryptohash", false);
        chkActive = styledCheckBox("docseries.label.active", true);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UI_FONT);

        // Tab 1: General & Formatting
        JPanel generalTab = new JPanel(new GridBagLayout());
        generalTab.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        int r = 0;
        addRow(generalTab, r++, "docseries.label.doctype", cmbDocType);
        addRow(generalTab, r++, "docseries.label.code", txtCode);
        addRow(generalTab, r++, "docseries.label.name", txtName);
        addRow(generalTab, r++, "docseries.label.prefix", txtPrefixTemplate);
        addRow(generalTab, r++, "docseries.label.suffix", txtSuffixTemplate);
        addRow(generalTab, r++, "docseries.label.separator", txtSeparator);
        addRow(generalTab, r++, "docseries.label.padding", txtPaddingDigits);
        addRow(generalTab, r++, "docseries.label.startnumber", txtStartNumber);
        addRow(generalTab, r++, "docseries.label.endnumber", txtEndNumber);
        addRow(generalTab, r++, "docseries.label.increment", txtIncrementBy);
        addRow(generalTab, r++, "docseries.label.resetpolicy", cmbResetPolicy);
        addRow(generalTab, r++, "docseries.col.index", lblCurrentIndex);
        addFiller(generalTab, r);

        // Tab 2: Scope & Fiscal
        JPanel scopeTab = new JPanel(new GridBagLayout());
        scopeTab.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        int sr = 0;
        addRow(scopeTab, sr++, "docseries.label.locale", txtLocaleCode);
        addRow(scopeTab, sr++, "docseries.label.store", txtStoreId);
        addRow(scopeTab, sr++, "docseries.label.terminal", txtTerminalId);
        addRow(scopeTab, sr++, "docseries.label.fiscalcode", txtFiscalCode);
        addRow(scopeTab, sr++, "docseries.label.regstatus", lblRegistrationStatus);

        JPanel flags = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        flags.add(chkGapless);
        flags.add(chkCryptoHash);
        flags.add(chkActive);
        GridBagConstraints gbcFlags = new GridBagConstraints();
        gbcFlags.gridx = 0;
        gbcFlags.gridy = sr++;
        gbcFlags.gridwidth = 2;
        gbcFlags.anchor = GridBagConstraints.WEST;
        gbcFlags.insets = new Insets(8, 4, 4, 4);
        scopeTab.add(flags, gbcFlags);
        addFiller(scopeTab, sr);

        tabs.addTab(AppLocal.getIntString("docseries.panel.details"), generalTab);
        tabs.addTab(AppLocal.getIntString("docseries.col.scope") + " / " + AppLocal.getIntString("docseries.col.registration"), scopeTab);
        add(tabs, BorderLayout.CENTER);

        // Bottom live preview bar
        JPanel previewBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        previewBar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, javax.swing.UIManager.getColor("Separator.foreground")));
        btnPreview = new JButton(AppLocal.getIntString("docseries.btn.preview"));
        btnPreview.setFont(UI_FONT);
        btnPreview.setPreferredSize(new Dimension(170, 38));
        var previewIcon = getClass().getResource("/com/openbravo/images/search24.png");
        if (previewIcon != null) {
            btnPreview.setIcon(new ImageIcon(previewIcon));
        }
        btnPreview.addActionListener(e -> updatePreview());

        lblPreviewValue = new JLabel("-");
        lblPreviewValue.setFont(new Font("Arial", Font.BOLD, 16));
        previewBar.add(btnPreview);
        previewBar.add(lblPreviewValue);
        add(previewBar, BorderLayout.SOUTH);
    }

    private void attachDirtyListeners() {
        if (dirty == null) {
            return;
        }
        txtCode.getDocument().addDocumentListener(dirty);
        txtName.getDocument().addDocumentListener(dirty);
        txtPrefixTemplate.getDocument().addDocumentListener(dirty);
        txtSuffixTemplate.getDocument().addDocumentListener(dirty);
        txtSeparator.getDocument().addDocumentListener(dirty);
        txtPaddingDigits.getDocument().addDocumentListener(dirty);
        txtStartNumber.getDocument().addDocumentListener(dirty);
        txtEndNumber.getDocument().addDocumentListener(dirty);
        txtIncrementBy.getDocument().addDocumentListener(dirty);
        txtStoreId.getDocument().addDocumentListener(dirty);
        txtTerminalId.getDocument().addDocumentListener(dirty);
        txtLocaleCode.getDocument().addDocumentListener(dirty);
        txtFiscalCode.getDocument().addDocumentListener(dirty);
        cmbDocType.addActionListener(dirty);
        cmbResetPolicy.addActionListener(dirty);
        chkGapless.addActionListener(dirty);
        chkCryptoHash.addActionListener(dirty);
        chkActive.addActionListener(dirty);
    }

    private void anchorUrns() {
        setName("kriolos:admin:doc-series:editor");
        btnPreview.setName("kriolos:admin:doc-series:btn-preview");
        lblPreviewValue.setName("kriolos:admin:doc-series:preview-label");
    }

    @Override
    public void writeValueEOF() {
        currentValue = null;
        currentId = null;
        cmbDocType.setSelectedItem(DocumentType.SALE_INVOICE.code());
        txtCode.setText("");
        txtName.setText("");
        txtPrefixTemplate.setText("");
        txtSuffixTemplate.setText("");
        txtSeparator.setText("/");
        txtPaddingDigits.setText("6");
        txtStartNumber.setText("1");
        txtEndNumber.setText("");
        txtIncrementBy.setText("1");
        cmbResetPolicy.setSelectedItem(ResetPolicy.NEVER);
        txtStoreId.setText(DocumentSeriesInfo.ALL_STORES);
        txtTerminalId.setText(DocumentSeriesInfo.ALL_TERMINALS);
        txtLocaleCode.setText(DocumentSeriesInfo.DEFAULT_LOCALE);
        txtFiscalCode.setText("");
        lblRegistrationStatus.setText("-");
        lblCurrentIndex.setText("0");
        chkGapless.setSelected(true);
        chkCryptoHash.setSelected(false);
        chkActive.setSelected(true);
        setAllFieldsEnabled(false);
        lblPreviewValue.setText("-");
    }

    @Override
    public void writeValueInsert() {
        currentValue = null;
        currentId = UUID.randomUUID().toString();
        cmbDocType.setSelectedItem(DocumentType.SALE_INVOICE.code());
        txtCode.setText(Year.now().getValue() + "A");
        txtName.setText("");
        txtPrefixTemplate.setText("{DOC_CODE}/{YEAR}/");
        txtSuffixTemplate.setText("");
        txtSeparator.setText("/");
        txtPaddingDigits.setText("6");
        txtStartNumber.setText("1");
        txtEndNumber.setText("");
        txtIncrementBy.setText("1");
        cmbResetPolicy.setSelectedItem(ResetPolicy.NEVER);
        txtStoreId.setText(DocumentSeriesInfo.ALL_STORES);
        txtTerminalId.setText(DocumentSeriesInfo.ALL_TERMINALS);
        txtLocaleCode.setText(DocumentSeriesInfo.DEFAULT_LOCALE);
        txtFiscalCode.setText("");
        lblRegistrationStatus.setText(RegistrationStatus.NOT_REQUIRED.name());
        lblCurrentIndex.setText("0");
        chkGapless.setSelected(true);
        chkCryptoHash.setSelected(false);
        chkActive.setSelected(true);
        setAllFieldsEnabled(true);
        updatePreview();
    }

    @Override
    public void writeValueEdit(DocumentSeriesInfo value) {
        populateFrom(value);
        boolean editableStructure = !value.isUsed();
        setStructuralFieldsEnabled(editableStructure);
        txtName.setEnabled(true);
        txtEndNumber.setEnabled(true);
        txtFiscalCode.setEnabled(true);
        chkActive.setEnabled(true);
        btnPreview.setEnabled(true);
    }

    @Override
    public void writeValueDelete(DocumentSeriesInfo value) {
        populateFrom(value);
        setAllFieldsEnabled(false);
    }

    @Override
    public void refresh() {
        updatePreview();
    }

    @Override
    public Component getComponent() {
        return this;
    }

    @Override
    public DocumentSeriesInfo createValue() throws BasicException {
        try {
            String id = currentId != null ? currentId : UUID.randomUUID().toString();
            String docType = String.valueOf(cmbDocType.getSelectedItem()).trim();
            Long endNum = txtEndNumber.getText().isBlank() ? null : Long.parseLong(txtEndNumber.getText().trim());
            String fiscal = txtFiscalCode.getText().isBlank() ? null : txtFiscalCode.getText().trim();
            RegistrationStatus regStatus = currentValue != null
                    ? currentValue.registrationStatus()
                    : (fiscal != null ? RegistrationStatus.REGISTERED : RegistrationStatus.NOT_REQUIRED);
            Instant now = Instant.now();
            return new DocumentSeriesInfo(
                    id,
                    currentValue != null ? currentValue.companyId() : DocumentSeriesInfo.DEFAULT_COMPANY,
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
                    endNum,
                    currentValue != null ? currentValue.currentIndex() : 0L,
                    Integer.parseInt(txtIncrementBy.getText().trim()),
                    (ResetPolicy) cmbResetPolicy.getSelectedItem(),
                    currentValue != null ? currentValue.lastResetDate() : null,
                    fiscal,
                    regStatus,
                    currentValue != null ? currentValue.registeredAt() : null,
                    chkGapless.isSelected(),
                    chkCryptoHash.isSelected(),
                    currentValue != null ? currentValue.startDate() : null,
                    currentValue != null ? currentValue.endDate() : null,
                    chkActive.isSelected(),
                    currentValue != null ? currentValue.createdAt() : now,
                    now
            );
        } catch (Exception ex) {
            throw new BasicException("Invalid document series values: " + ex.getMessage(), ex);
        }
    }

    public void updatePreview() {
        try {
            String docType = String.valueOf(cmbDocType.getSelectedItem());
            String code = txtCode.getText().isBlank() ? "2026A" : txtCode.getText().trim();
            int pad = Integer.parseInt(txtPaddingDigits.getText().trim());
            long start = Long.parseLong(txtStartNumber.getText().trim());
            long seq = (currentValue != null && currentValue.currentIndex() > 0)
                    ? currentValue.currentIndex() + currentValue.incrementBy()
                    : start;
            DocumentSeriesInfo model = new DocumentSeriesInfo(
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
                    model, seq, Instant.now(), ZoneId.systemDefault()));
        } catch (Exception ex) {
            lblPreviewValue.setText("-");
        }
    }

    DocumentSeriesInfo getCurrentValue() {
        return currentValue;
    }

    JTextField getPrefixTemplateField() {
        return txtPrefixTemplate;
    }

    String getPreviewText() {
        return lblPreviewValue.getText();
    }

    private void populateFrom(DocumentSeriesInfo info) {
        currentValue = info;
        currentId = info.id();
        cmbDocType.setSelectedItem(info.docType());
        txtCode.setText(info.code());
        txtName.setText(info.name());
        txtPrefixTemplate.setText(info.prefixTemplate() == null ? "" : info.prefixTemplate());
        txtSuffixTemplate.setText(info.suffixTemplate() == null ? "" : info.suffixTemplate());
        txtSeparator.setText(info.separatorChar());
        txtPaddingDigits.setText(String.valueOf(info.paddingDigits()));
        txtStartNumber.setText(String.valueOf(info.startNumber()));
        txtEndNumber.setText(info.endNumber() == null ? "" : String.valueOf(info.endNumber()));
        txtIncrementBy.setText(String.valueOf(info.incrementBy()));
        cmbResetPolicy.setSelectedItem(info.resetPolicy());
        txtStoreId.setText(info.storeId());
        txtTerminalId.setText(info.terminalId());
        txtLocaleCode.setText(info.localeCode());
        txtFiscalCode.setText(info.fiscalCertificationCode() == null ? "" : info.fiscalCertificationCode());
        lblRegistrationStatus.setText(info.registrationStatus().name());
        lblCurrentIndex.setText(String.valueOf(info.currentIndex()));
        chkGapless.setSelected(info.gaplessMandatory());
        chkCryptoHash.setSelected(info.requiresCryptoHash());
        chkActive.setSelected(info.active());
        updatePreview();
    }

    private void setAllFieldsEnabled(boolean enabled) {
        setStructuralFieldsEnabled(enabled);
        txtName.setEnabled(enabled);
        txtEndNumber.setEnabled(enabled);
        txtFiscalCode.setEnabled(enabled);
        chkActive.setEnabled(enabled);
        btnPreview.setEnabled(enabled);
    }

    private void setStructuralFieldsEnabled(boolean enabled) {
        cmbDocType.setEnabled(enabled);
        txtCode.setEnabled(enabled);
        txtPrefixTemplate.setEnabled(enabled);
        txtSuffixTemplate.setEnabled(enabled);
        txtSeparator.setEnabled(enabled);
        txtPaddingDigits.setEnabled(enabled);
        txtStartNumber.setEnabled(enabled);
        txtIncrementBy.setEnabled(enabled);
        cmbResetPolicy.setEnabled(enabled);
        txtStoreId.setEnabled(enabled);
        txtTerminalId.setEnabled(enabled);
        txtLocaleCode.setEnabled(enabled);
        chkGapless.setEnabled(enabled);
        chkCryptoHash.setEnabled(enabled);
    }

    private static JTextField styledField(int cols) {
        JTextField tf = new JTextField(cols);
        tf.setFont(UI_FONT);
        tf.setPreferredSize(FIELD_SIZE);
        return tf;
    }

    private static <T> JComboBox<T> styledCombo(JComboBox<T> combo) {
        combo.setFont(UI_FONT);
        combo.setPreferredSize(FIELD_SIZE);
        return combo;
    }

    private static JLabel styledValueLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(UI_FONT_BOLD);
        lbl.setPreferredSize(FIELD_SIZE);
        return lbl;
    }

    private static JCheckBox styledCheckBox(String key, boolean selected) {
        JCheckBox cb = new JCheckBox(AppLocal.getIntString(key), selected);
        cb.setFont(UI_FONT);
        return cb;
    }

    private static void addRow(JPanel panel, int row, String labelKey, JComponent field) {
        JLabel label = new JLabel(AppLocal.getIntString(labelKey));
        label.setFont(UI_FONT);
        label.setPreferredSize(LABEL_SIZE);

        GridBagConstraints gbcLabel = new GridBagConstraints();
        gbcLabel.gridx = 0;
        gbcLabel.gridy = row;
        gbcLabel.anchor = GridBagConstraints.WEST;
        gbcLabel.insets = new Insets(4, 4, 4, 10);
        panel.add(label, gbcLabel);

        GridBagConstraints gbcField = new GridBagConstraints();
        gbcField.gridx = 1;
        gbcField.gridy = row;
        gbcField.fill = GridBagConstraints.HORIZONTAL;
        gbcField.weightx = 1.0;
        gbcField.insets = new Insets(4, 4, 4, 4);
        panel.add(field, gbcField);
    }

    private static void addFiller(JPanel panel, int row) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 2;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.VERTICAL;
        panel.add(new JPanel(), gbc);
    }
}
