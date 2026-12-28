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
package com.openbravo.pos.config;

import com.openbravo.pos.panels.JPanelView;
import com.openbravo.pos.panels.AppView;
import com.openbravo.basic.AppLocal;
import com.openbravo.pos.spi.config.AppProperties;
import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.JMessagePanel;
import com.openbravo.data.gui.MessageInf;
import java.awt.HeadlessException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EventListener;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.*;

/**
 *
 * @author adrianromero
 */
public class JPanelConfiguration extends JPanel implements JPanelView {

    private final static Logger LOGGER = Logger.getLogger(JPanelConfiguration.class.getName());

    private static final long serialVersionUID = 1L;

    private List<PanelConfig> m_panelconfig;
    private CloseEventListener closeEventListener = null;
    private AppView m_oApp = null;

    private AppConfig config;

    /**
     * Creates new form JPanelConfiguration
     *
     * @param oApp
     */
    public JPanelConfiguration(AppView oApp) {
        this(oApp.getProperties());
        this.m_oApp = oApp;
        jbtnExit.setVisible(false);
    }

    /**
     *
     * @param props
     */
    public JPanelConfiguration(AppProperties props) {

        initComponents();
        config = AppConfig.getInstance();

        m_panelconfig = new ArrayList<>();

        PanelConfig panel;

        panel = new JPanelConfigDatabase();
        m_panelconfig.add(panel);
        jPanelDatabase.add(panel.getConfigComponent());

        panel = new JPanelConfigGeneral();
        m_panelconfig.add(panel);
        jPanelGeneral.add(panel.getConfigComponent());

        panel = new JPanelConfigLocale();
        m_panelconfig.add(panel);
        jPanelLocale.add(panel.getConfigComponent());

        panel = new JPanelConfigPayment();
        m_panelconfig.add(panel);
        jPanelPayment.add(panel.getConfigComponent());

        panel = new JPanelConfigPeripheral();
        m_panelconfig.add(panel);
        jPanelPeripheral.add(panel.getConfigComponent());

        panel = new JPanelConfigSystem();
        m_panelconfig.add(panel);
        jPanelSystem.add(panel.getConfigComponent());

        panel = new JPanelTicketSetup();
        m_panelconfig.add(panel);
        jPanelTicketSetup.add(panel.getConfigComponent());

        panel = new JPanelConfigCompany();
        m_panelconfig.add(panel);
        jPanelCompany.add(panel.getConfigComponent());
        
        loadProperties();

    }

    private void restoreProperties() {
        try {
            config.setFactoryConfig();
            m_panelconfig.forEach(c -> {
                c.loadProperties(config);
            });
        } catch (Exception e) {
            JMessagePanel.showMessage(this,
                    new MessageInf(MessageInf.SGN_WARNING,
                            AppLocal.getIntString("message.cannotrestoreconfig"), e));
        }
    }

    private void loadProperties() {

        try {
            config.load();
            m_panelconfig.forEach(c -> {
                c.loadProperties(config);
            });
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "loading properties", e);
            JMessagePanel.showMessage(this,
                    new MessageInf(MessageInf.SGN_WARNING,
                            AppLocal.getIntString("message.cannotloadconfig"), e));
        }
    }

    private void saveProperties() {
        try {
            // Garante que a pasta pai existe antes de salvar
            java.io.File parent = config.getConfigFile().getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }

            m_panelconfig.forEach(c -> c.saveProperties(config));
            config.save();

            // Synchronize with database-backed ApplicationConfigurationService if running in active application
            if (m_oApp != null) {
                try {
                    ApplicationConfigurationService appConfigService = m_oApp.getBean(ApplicationConfigurationService.class);
                    if (appConfigService != null && config.getProperties() != null) {
                        for (String key : config.getProperties().stringPropertyNames()) {
                            String value = config.getProperty(key);
                            if (value != null) {
                                if (key.startsWith("company.") || key.startsWith("currency.") || key.startsWith("tax.") || key.startsWith("tkt.")) {
                                    appConfigService.setGlobalProperty(key, value);
                                } else if (key.startsWith("machine.")) {
                                    appConfigService.setProperty(key, value);
                                }
                            }
                        }
                        LOGGER.log(Level.INFO, "Synchronized settings to ApplicationConfigurationService database.");
                    }
                } catch (Exception ex) {
                    LOGGER.log(Level.WARNING, "Could not synchronize configuration to database: " + ex.getMessage(), ex);
                }
            }

            JOptionPane.showMessageDialog(this,
                    AppLocal.getIntString("message.restartchanges"),
                    AppLocal.getIntString("message.title"),
                    JOptionPane.INFORMATION_MESSAGE);

            // Event on successful save
            if (closeEventListener != null) {
                closeEventListener.windowClosed(new CloseEvent(this));
            }
        } catch (HeadlessException | IOException e) {
            LOGGER.log(Level.SEVERE, "Error saving configuration file", e);
            JMessagePanel.showMessage(this,
                    new MessageInf(MessageInf.SGN_WARNING,
                            AppLocal.getIntString("message.cannotsaveconfig"), e));
        }
    }

    /**
     *
     * @return
     */
    @Override
    public JComponent getComponent() {
        return this;
    }

    /**
     *
     * @return
     */
    @Override
    public String getTitle() {
        return AppLocal.getIntString("Menu.Configuration");
    }

    /**
     *
     * @throws BasicException
     */
    @Override
    public void activate() throws BasicException {
        loadProperties();
    }

    public void setCloseListener(CloseEventListener ev) {
        closeEventListener = ev;
    }

    /**
     *
     * @return
     */
    @Override
    public boolean deactivate() {

        boolean haschanged = false;
        for (PanelConfig c : m_panelconfig) {
            if (c.hasChanged()) {
                haschanged = true;
            }
        }

        if (haschanged) {
            int res = JOptionPane.showConfirmDialog(this,
                    AppLocal.getIntString("message.wannasave"),
                    AppLocal.getIntString("title.editor"),
                    JOptionPane.YES_NO_CANCEL_OPTION,
                    JOptionPane.QUESTION_MESSAGE);

            if (res == JOptionPane.YES_OPTION) {
                saveProperties();
                return true;
            } else {
                return res == JOptionPane.NO_OPTION;
            }
        } else {
            return true;
        }
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    private void initComponents() {

        setName("kriolos:config:configuration");

        jTabbedPane1 = new JTabbedPane();
        jPanelGeneral = new JPanel();
        jPanelLocale = new JPanel();
        jPanelPayment = new JPanel();
        jPanelPeripheral = new JPanel();
        jPanelSystem = new JPanel();
        jPanelTicketSetup = new JPanel();
        jPanelCompany = new JPanel();
        jPanelDatabase = new JPanel();
        jPanel1 = new JPanel();
        jbtnRestore = new JButton();
        jbtnExit = new JButton();
        jbtnSave = new JButton();

        setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        setMinimumSize(new java.awt.Dimension(0, 0));
        setPreferredSize(new java.awt.Dimension(950, 600));

        jTabbedPane1.setAutoscrolls(true);
        jTabbedPane1.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jTabbedPane1.setOpaque(true);
        jTabbedPane1.setPreferredSize(new java.awt.Dimension(930, 530));

        jPanelGeneral.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jPanelGeneral.setPreferredSize(new java.awt.Dimension(0, 400));
        jPanelGeneral.setLayout(new BoxLayout(jPanelGeneral, BoxLayout.LINE_AXIS));
        java.util.ResourceBundle bundle = java.util.ResourceBundle.getBundle("pos_messages"); // NOI18N
        jTabbedPane1.addTab(bundle.getString("jpanelconfiguration.tab.general.title"), jPanelGeneral); // NOI18N

        jPanelLocale.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        jPanelLocale.setPreferredSize(new java.awt.Dimension(0, 400));
        jPanelLocale.setLayout(new BoxLayout(jPanelLocale, BoxLayout.LINE_AXIS));
        jTabbedPane1.addTab(bundle.getString("jpanelconfiguration.tab.locale.title"), jPanelLocale); // NOI18N

        jPanelPayment.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        jPanelPayment.setPreferredSize(new java.awt.Dimension(0, 400));
        jPanelPayment.setLayout(new BoxLayout(jPanelPayment, BoxLayout.LINE_AXIS));
        jTabbedPane1.addTab(bundle.getString("jpanelconfiguration.tab.payment_method.title"), jPanelPayment); // NOI18N

        jPanelPeripheral.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        jPanelPeripheral.setPreferredSize(new java.awt.Dimension(0, 400));
        jPanelPeripheral.setLayout(new BoxLayout(jPanelPeripheral, BoxLayout.LINE_AXIS));
        jTabbedPane1.addTab(bundle.getString("jpanelconfiguration.tab.peripherals.title"), jPanelPeripheral); // NOI18N

        jPanelSystem.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        jPanelSystem.setPreferredSize(new java.awt.Dimension(0, 400));
        jPanelSystem.setLayout(new BoxLayout(jPanelSystem, BoxLayout.LINE_AXIS));
        jTabbedPane1.addTab(bundle.getString("jpanelconfiguration.tab.system_options.title"), jPanelSystem); // NOI18N

        jPanelTicketSetup.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        jPanelTicketSetup.setPreferredSize(new java.awt.Dimension(0, 400));
        jPanelTicketSetup.setLayout(new BoxLayout(jPanelTicketSetup, BoxLayout.LINE_AXIS));
        jTabbedPane1.addTab(bundle.getString("jpanelconfiguration.tab.ticket_setup.title"), jPanelTicketSetup); // NOI18N

        jPanelCompany.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jPanelCompany.setLayout(new BoxLayout(jPanelCompany, BoxLayout.LINE_AXIS));
        jTabbedPane1.addTab(bundle.getString("jpanelconfiguration.tab.company.title"), jPanelCompany); // NOI18N

        jPanelDatabase.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        jPanelDatabase.setPreferredSize(new java.awt.Dimension(0, 400));
        jPanelDatabase.setLayout(new BoxLayout(jPanelDatabase, BoxLayout.LINE_AXIS));
        jTabbedPane1.addTab(bundle.getString("jpanelconfiguration.tab.database.title"), jPanelDatabase); // NOI18N

        jbtnRestore.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        jbtnRestore.setText(AppLocal.getIntString("button.factory")); // NOI18N
        jbtnRestore.setToolTipText(jbtnRestore.getText());
        jbtnRestore.setMaximumSize(new java.awt.Dimension(103, 33));
        jbtnRestore.setMinimumSize(new java.awt.Dimension(103, 33));
        jbtnRestore.setPreferredSize(new java.awt.Dimension(110, 45));
        jbtnRestore.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jbtnRestoreActionPerformed();
            }
        });

        jbtnExit.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        jbtnExit.setText(AppLocal.getIntString("button.exit")); // NOI18N
        jbtnExit.setToolTipText(jbtnExit.getText());
        jbtnExit.setMaximumSize(new java.awt.Dimension(70, 33));
        jbtnExit.setMinimumSize(new java.awt.Dimension(70, 33));
        jbtnExit.setPreferredSize(new java.awt.Dimension(110, 45));
        jbtnExit.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jbtnExitActionPerformed();
            }
        });

        jbtnSave.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N
        jbtnSave.setText(AppLocal.getIntString("button.save")); // NOI18N
        jbtnSave.setToolTipText(jbtnSave.getText());
        jbtnSave.setMaximumSize(new java.awt.Dimension(70, 33));
        jbtnSave.setMinimumSize(new java.awt.Dimension(70, 33));
        jbtnSave.setPreferredSize(new java.awt.Dimension(110, 45));
        jbtnSave.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jbtnSaveActionPerformed();
            }
        });

        GroupLayout jPanel1Layout = new GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addComponent(jbtnSave, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jbtnRestore, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jbtnExit, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addContainerGap(31, Short.MAX_VALUE))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                .addComponent(jbtnRestore, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addComponent(jbtnExit, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addComponent(jbtnSave, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
        );

        GroupLayout layout = new GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                    .addComponent(jPanel1, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jTabbedPane1, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                .addContainerGap(GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(GroupLayout.Alignment.LEADING)
            .addGroup(GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jTabbedPane1, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jPanel1, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );
        jTabbedPane1.setName("kriolos:config:configuration:tabs");
        jbtnSave.setName("kriolos:config:configuration:btn-save");
        jbtnRestore.setName("kriolos:config:configuration:btn-restore");
        jbtnExit.setName("kriolos:config:configuration:btn-exit");
    }

    private void jbtnRestoreActionPerformed() {

        if (JOptionPane.showConfirmDialog(this,
                AppLocal.getIntString("message.configfactory"),
                AppLocal.getIntString("message.title"),
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION) {
            restoreProperties();
        }

    }

    private void jbtnSaveActionPerformed() {

        saveProperties();

    }

    private void jbtnExitActionPerformed() {
        if (deactivate() && closeEventListener != null) {
            closeEventListener.windowClosed(new CloseEvent(this));
        }

    }

    private JPanel jPanel1;
    private JPanel jPanelCompany;
    private JPanel jPanelDatabase;
    private JPanel jPanelGeneral;
    private JPanel jPanelLocale;
    private JPanel jPanelPayment;
    private JPanel jPanelPeripheral;
    private JPanel jPanelSystem;
    private JPanel jPanelTicketSetup;
    private JTabbedPane jTabbedPane1;
    private JButton jbtnExit;
    private JButton jbtnRestore;
    private JButton jbtnSave;

    public interface CloseEventListener extends EventListener {

        void windowClosed(CloseEvent e);
    }

    public class CloseEvent extends java.util.EventObject {

        private static final long serialVersionUID = 1L;

        public CloseEvent(Object source) {
            super(source);
        }

        @Override
        public String toString() {
            return CloseEvent.class.getName();
        }
    }
}
