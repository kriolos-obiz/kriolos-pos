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
package com.openbravo.pos.reports;

import com.openbravo.basic.AppLocal;
import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.MessageInf;
import com.openbravo.data.loader.BaseSentence;
import com.openbravo.data.loader.SentenceList;
import com.openbravo.data.loader.Session;
import com.openbravo.data.user.EditorCreator;
import com.openbravo.pos.container.BeanFactoryApp;
import com.openbravo.pos.container.BeanFactoryException;
import com.openbravo.pos.panels.AppView;
import com.openbravo.pos.panels.JPanelView;
import com.openbravo.pos.sales.TaxService;
import com.openbravo.pos.sales.TaxesLogic;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.io.Serial;
import java.sql.Connection;
import java.util.HashMap;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Abstract programmatic Swing base panel for JasperReports views with collapsible filter headers.
 */
@SuppressWarnings("rawtypes")
public abstract class JPanelReport extends JPanel implements JPanelView, BeanFactoryApp {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final Logger LOGGER = Logger.getLogger(JPanelReport.class.getName());
    private JRViewer400 reportviewer = null;
    private EditorCreator editor = null;
    protected AppView m_App;
    private Session s;
    private Connection con;
    protected SentenceList taxsent;
    protected TaxesLogic taxeslogic;

    // UI Components
    private JButton jButton1;
    private JPanel jPanelFilter;
    private JPanel jPanelHeader;
    private JToggleButton jToggleFilter;

    public JPanelReport() {
        initComponents();
        initDomainAdapters();
    }

    private void initDomainAdapters() {
        setName("kriolos:reports:report-panel");
        jPanelFilter.setName("kriolos:reports:filter-panel");
        jButton1.setName("kriolos:reports:btn-run");
        jToggleFilter.setName("kriolos:reports:btn-toggle-filter");
    }

    @Override
    public void init(AppView app) throws BeanFactoryException {
        m_App = app;

        TaxService taxService = app.getBean(TaxService.class);
        if (taxService != null) {
            taxeslogic = new TaxesLogic(taxService.getTaxListAll());
        }

        editor = getEditorCreator();
        if (editor instanceof ReportEditorCreator reportEditorCreator) {
            jPanelFilter.add(reportEditorCreator.getComponent(), BorderLayout.CENTER);
        }

        reportviewer = new JRViewer400(null);
        add(reportviewer, BorderLayout.CENTER);
    }

    @Override
    public Object getBean() {
        return this;
    }

    protected abstract String getReport();

    protected abstract String getResourceBundle();

    protected abstract BaseSentence getSentence();

    protected abstract ReportFields getReportFields();

    protected EditorCreator getEditorCreator() {
        return null;
    }

    @Override
    public JComponent getComponent() {
        return this;
    }

    @Override
    public void activate() throws BasicException {
        setVisibleFilter(true);
        if (taxeslogic == null && m_App != null) {
            TaxService taxService = m_App.getBean(TaxService.class);
            if (taxService != null) {
                taxeslogic = new TaxesLogic(taxService.getTaxListAll());
            }
        }
    }

    @Override
    public boolean deactivate() {
        if (reportviewer != null) {
            reportviewer.loadJasperPrint(null);
        }
        return true;
    }

    protected void setVisibleButtonFilter(boolean value) {
        jToggleFilter.setVisible(value);
    }

    protected void setVisibleFilter(boolean value) {
        jToggleFilter.setSelected(value);
        jToggleFilterActionPerformed(null);
    }

    private void launchreport() {
        m_App.waitCursorBegin();

        String reportFilename = getReport();
        LOGGER.log(Level.INFO, "Launch report file: {0}", reportFilename);
        try {
            String res = getResourceBundle();
            Object params = (editor == null) ? null : editor.createValue();
            BaseSentence statement = getSentence();
            ReportFields fields = getReportFields();

            Map<String, Object> reportparams = new HashMap<>();
            reportparams.put("ARG", params);
            if (res != null) {
                reportparams.put("REPORT_RESOURCE_BUNDLE", ResourceBundle.getBundle(res));
            }
            reportparams.put("TAXESLOGIC", taxeslogic);

            PrintReportUtils.loadReport(reportviewer, reportFilename, statement, fields, params, reportparams);

            setVisibleFilter(false);
        } catch (Throwable ex) {
            LOGGER.log(Level.SEVERE, "Exception launch report file: " + reportFilename, ex);
            MessageInf.showDialogWarn(this, "<html>" + AppLocal.getIntString("message.cannotloadreportdata") + "<br>" + reportFilename, ex);
        } finally {
            m_App.waitCursorEnd();
        }
    }

    private void initComponents() {
        setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        setFont(new Font("Arial", Font.PLAIN, 12));
        setLayout(new BorderLayout());

        jPanelHeader = new JPanel(new BorderLayout());

        jPanelFilter = new JPanel(new BorderLayout());
        jPanelHeader.add(jPanelFilter, BorderLayout.CENTER);

        var actionsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 5));

        jToggleFilter = new JToggleButton();
        var downIcon = getClass().getResource("/com/openbravo/images/1downarrow.png");
        if (downIcon != null) {
            jToggleFilter.setIcon(new ImageIcon(downIcon));
        }
        var upIcon = getClass().getResource("/com/openbravo/images/1uparrow.png");
        if (upIcon != null) {
            jToggleFilter.setSelectedIcon(new ImageIcon(upIcon));
        }
        jToggleFilter.setSelected(true);
        jToggleFilter.setToolTipText("Hide/Show Filter");
        jToggleFilter.setPreferredSize(new Dimension(80, 45));
        jToggleFilter.addActionListener(this::jToggleFilterActionPerformed);
        actionsPanel.add(jToggleFilter);

        jButton1 = new JButton();
        jButton1.setFont(new Font("Arial", Font.PLAIN, 12));
        var okIcon = getClass().getResource("/com/openbravo/images/ok.png");
        if (okIcon != null) {
            jButton1.setIcon(new ImageIcon(okIcon));
        }
        jButton1.setText(AppLocal.getIntString("button.executereport"));
        jButton1.setToolTipText("Execute Report");
        jButton1.setPreferredSize(new Dimension(150, 45));
        jButton1.addActionListener(this::jButton1ActionPerformed);
        actionsPanel.add(jButton1);

        jPanelHeader.add(actionsPanel, BorderLayout.SOUTH);
        add(jPanelHeader, BorderLayout.NORTH);
    }

    private void jButton1ActionPerformed(ActionEvent evt) {
        launchreport();
    }

    private void jToggleFilterActionPerformed(ActionEvent evt) {
        jPanelFilter.setVisible(jToggleFilter.isSelected());
    }

    // Component Getters for Automation & Testing
    public JPanel getFilterPanel() {
        return jPanelFilter;
    }

    public JButton getBtnRun() {
        return jButton1;
    }

    public JToggleButton getBtnToggleFilter() {
        return jToggleFilter;
    }
}
