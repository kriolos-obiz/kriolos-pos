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
import com.openbravo.data.gui.MessageInf;
import com.openbravo.data.user.DirtyManager;
import com.openbravo.data.user.EditorRecord;
import com.openbravo.data.user.ListProvider;
import com.openbravo.data.user.SaveProvider;
import com.openbravo.pos.docseries.BootstrapLocaleSeriesCommand;
import com.openbravo.pos.docseries.CreateDocumentSeriesCommand;
import com.openbravo.pos.docseries.DataLogicDocumentSeries;
import com.openbravo.pos.docseries.DocumentSeriesInfo;
import com.openbravo.pos.docseries.DocumentSeriesService;
import com.openbravo.pos.docseries.RegisterDocumentSeriesCommand;
import com.openbravo.pos.docseries.RegistrationStatus;
import com.openbravo.pos.docseries.UpdateDocumentSeriesCommand;
import com.openbravo.pos.panels.JPanelTable;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.Serial;
import java.time.Instant;
import java.time.Year;
import java.util.List;
import javax.swing.DefaultListCellRenderer;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.ListCellRenderer;

/**
 * Standard KriolOS {@link JPanelTable} maintenance screen for Document Number Series (GitHub Issue #87).
 * <p>
 * Inherits the standard KriolOS master-detail chrome ({@code JListNavigator} + {@code JLabelDirty}
 * + {@code JCounter} + {@code JNavigator} + {@code JSaver}) and adds toolbar extras for one-click
 * locale bootstrapping ({@code pt-PT}, {@code pt-CV}, {@code default}), fiscal certification code
 * registration, and one-click {@code active = false} toggling.
 */
public class DocumentSeriesPanel extends JPanelTable {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final Font UI_FONT = new Font("Arial", Font.PLAIN, 14);

    private DocumentSeriesService seriesService;
    private DocumentSeriesView editor;

    private JComboBox<String> cmbBootstrapLocale;
    private JTextField txtBootstrapYear;
    private JButton btnBootstrap;
    private JButton btnRegister;
    private JButton btnToggleActive;

    public DocumentSeriesPanel() {
        setName("kriolos:admin:doc-series:panel");
    }

    /**
     * Headless / dependency-injected constructor for unit testing without full {@code AppView}.
     */
    public DocumentSeriesPanel(DocumentSeriesService seriesService) {
        this();
        this.dirty = new DirtyManager();
        this.seriesService = seriesService;
        init();
    }

    @Override
    protected void init() {
        if (this.seriesService == null && app != null) {
            DocumentSeriesService bean = app.getBean(DocumentSeriesService.class);
            this.seriesService = bean != null ? bean : new DataLogicDocumentSeries(app.getSession());
        }
        this.editor = new DocumentSeriesView(dirty);
    }

    @Override
    public EditorRecord<DocumentSeriesInfo> getEditor() {
        return editor;
    }

    @Override
    public ListProvider<DocumentSeriesInfo> getListProvider() {
        return new ListProvider<>() {
            @Override
            public List<DocumentSeriesInfo> loadData() throws BasicException {
                return seriesService == null ? List.of() : seriesService.listAll();
            }

            @Override
            public List<DocumentSeriesInfo> refreshData() throws BasicException {
                return loadData();
            }
        };
    }

    @Override
    public SaveProvider<DocumentSeriesInfo> getSaveProvider() {
        return new SaveProvider<>() {
            @Override
            public boolean canDelete() {
                return true;
            }

            @Override
            public boolean canInsert() {
                return true;
            }

            @Override
            public boolean canUpdate() {
                return true;
            }

            @Override
            public int insertData(DocumentSeriesInfo v) throws BasicException {
                seriesService.create(new CreateDocumentSeriesCommand(
                        v.id(), v.companyId(), v.storeId(), v.terminalId(), v.localeCode(),
                        v.docType(), v.code(), v.name(), v.prefixTemplate(), v.suffixTemplate(),
                        v.separatorChar(), v.paddingDigits(), v.startNumber(), v.endNumber(),
                        v.incrementBy(), v.resetPolicy(), v.fiscalCertificationCode(),
                        v.registrationStatus(), v.gaplessMandatory(), v.requiresCryptoHash(),
                        v.startDate(), v.endDate(), v.active()));
                return 1;
            }

            @Override
            public int updateData(DocumentSeriesInfo v) throws BasicException {
                if (v.isUsed()) {
                    seriesService.update(new UpdateDocumentSeriesCommand(
                            v.id(), v.name(), null, null, null, null, null,
                            v.endNumber(), null, null, null, null, v.active()));
                } else {
                    seriesService.update(new UpdateDocumentSeriesCommand(
                            v.id(), v.name(), v.prefixTemplate(), v.suffixTemplate(),
                            v.separatorChar(), v.paddingDigits(), v.startNumber(), v.endNumber(),
                            v.incrementBy(), v.resetPolicy(), v.startDate(), v.endDate(), v.active()));
                }
                return 1;
            }

            @Override
            public int deleteData(DocumentSeriesInfo v) throws BasicException {
                seriesService.delete(v.id());
                return 1;
            }
        };
    }

    @Override
    public ListCellRenderer getListCellRenderer() {
        return new DefaultListCellRenderer() {
            @Serial
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setFont(UI_FONT);
                if (value instanceof DocumentSeriesInfo s) {
                    String status = s.active() ? "" : " [OFF]";
                    setText(s.code() + " - " + s.name() + " (" + s.docType() + ")" + status);
                }
                return this;
            }
        };
    }

    @Override
    public Component getToolbarExtras() {
        JPanel extras = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));

        cmbBootstrapLocale = new JComboBox<>(new String[]{"pt-PT", "pt-CV", "default"});
        cmbBootstrapLocale.setFont(UI_FONT);
        cmbBootstrapLocale.setPreferredSize(new Dimension(95, 36));
        cmbBootstrapLocale.setName("kriolos:admin:doc-series:bootstrap-locale");

        txtBootstrapYear = new JTextField(String.valueOf(Year.now().getValue()), 4);
        txtBootstrapYear.setFont(UI_FONT);
        txtBootstrapYear.setPreferredSize(new Dimension(60, 36));
        txtBootstrapYear.setName("kriolos:admin:doc-series:bootstrap-year");

        btnBootstrap = toolbarButton("docseries.btn.bootstrap", "/com/openbravo/images/reload.png",
                "kriolos:admin:doc-series:btn-bootstrap");
        btnBootstrap.addActionListener(e -> performBootstrap());

        btnRegister = toolbarButton("docseries.btn.register", "/com/openbravo/images/ok.png",
                "kriolos:admin:doc-series:btn-register");
        btnRegister.addActionListener(e -> performRegisterPrompt());

        btnToggleActive = toolbarButton("docseries.btn.deactivate", "/com/openbravo/images/cancel.png",
                "kriolos:admin:doc-series:btn-toggle-active");
        btnToggleActive.addActionListener(e -> performToggleActive());

        extras.add(cmbBootstrapLocale);
        extras.add(txtBootstrapYear);
        extras.add(btnBootstrap);
        extras.add(btnRegister);
        extras.add(btnToggleActive);
        return extras;
    }

    @Override
    public String getTitle() {
        return AppLocal.getIntString("Menu.DocumentSeries");
    }

    public void performBootstrap() {
        if (seriesService == null) {
            return;
        }
        try {
            String locale = String.valueOf(cmbBootstrapLocale.getSelectedItem());
            int year = Integer.parseInt(txtBootstrapYear.getText().trim());
            seriesService.bootstrapLocale(new BootstrapLocaleSeriesCommand(
                    locale,
                    DocumentSeriesInfo.DEFAULT_COMPANY,
                    DocumentSeriesInfo.ALL_STORES,
                    DocumentSeriesInfo.ALL_TERMINALS,
                    year));
            if (bd != null) {
                bd.actionLoad();
            }
        } catch (Exception ex) {
            showError(ex);
        }
    }

    public void performToggleActive() {
        DocumentSeriesInfo selected = getSelectedSeries();
        if (seriesService == null || selected == null) {
            return;
        }
        try {
            if (selected.active()) {
                seriesService.deactivate(selected.id());
            } else {
                seriesService.activate(selected.id());
            }
            if (bd != null) {
                bd.actionLoad();
            }
        } catch (BasicException ex) {
            showError(ex);
        }
    }

    public void registerFiscalCode(String code) {
        DocumentSeriesInfo selected = getSelectedSeries();
        if (seriesService == null || selected == null) {
            return;
        }
        try {
            seriesService.registerManually(new RegisterDocumentSeriesCommand(
                    selected.id(), code, RegistrationStatus.REGISTERED, Instant.now()));
            if (bd != null) {
                bd.actionLoad();
            }
        } catch (Exception ex) {
            showError(ex);
        }
    }

    private void performRegisterPrompt() {
        DocumentSeriesInfo selected = getSelectedSeries();
        if (selected == null) {
            return;
        }
        String code = JOptionPane.showInputDialog(
                this,
                AppLocal.getIntString("docseries.prompt.fiscalcode"),
                selected.fiscalCertificationCode() == null ? "" : selected.fiscalCertificationCode());
        if (code != null && !code.isBlank()) {
            registerFiscalCode(code);
        }
    }

    private void showError(Exception ex) {
        if (!java.awt.GraphicsEnvironment.isHeadless()) {
            new MessageInf(MessageInf.SGN_WARNING, ex.getMessage(), ex).show(this);
        }
    }

    private JButton toolbarButton(String i18nKey, String iconPath, String urn) {
        JButton btn = new JButton(AppLocal.getIntString(i18nKey));
        btn.setFont(UI_FONT);
        btn.setPreferredSize(new Dimension(btn.getPreferredSize().width + 36, 36));
        btn.setFocusPainted(false);
        btn.setName(urn);
        var url = getClass().getResource(iconPath);
        if (url != null) {
            btn.setIcon(new ImageIcon(url));
        }
        return btn;
    }

    // Package-private accessors for headless EDT unit tests
    DocumentSeriesView getDocumentSeriesView() {
        return editor;
    }

    DocumentSeriesInfo getSelectedSeries() {
        return editor != null ? editor.getCurrentValue() : null;
    }

    JComboBox<String> getBootstrapLocaleCombo() {
        return cmbBootstrapLocale;
    }

    JTextField getBootstrapYearField() {
        return txtBootstrapYear;
    }

    int getLoadedSeriesCount() {
        return bd != null ? bd.getListModel().getSize() : 0;
    }
}
