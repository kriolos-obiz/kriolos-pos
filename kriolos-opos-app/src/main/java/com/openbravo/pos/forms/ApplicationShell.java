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
//    along with this program.  If not, see <http://www.gnu.org/licenses/>
package com.openbravo.pos.forms;

import com.openbravo.basic.AppLocal;
import com.openbravo.pos.spi.config.AppProperties;
import com.openbravo.pos.admin.AppUser;
import com.openbravo.pos.admin.AppUserView;
import com.openbravo.pos.admin.DataLogicSystem;
import com.openbravo.pos.admin.SecurityService;
import com.openbravo.pos.admin.SystemService;
import com.openbravo.pos.config.AppConfig;
import com.openbravo.pos.config.ApplicationConfigurationService;
import com.openbravo.pos.config.ApplicationProperties;
import com.openbravo.pos.container.BeanContainer;
import com.openbravo.pos.spi.config.BootstrapConfig;
import com.openbravo.pos.spi.config.BootstrapConfigFactory;
import com.openbravo.pos.spi.datasource.DataSourceFactory;
import com.openbravo.pos.spi.journal.JournalService;
import com.openbravo.pos.spi.journal.NoOpJournalService;
import javax.sql.DataSource;
import com.openbravo.pos.container.BeanFactoryApp;
import com.openbravo.pos.container.BeanFactoryException;
import com.openbravo.pos.panels.AppView;
import com.openbravo.pos.forms.components.AuthenticationPanel;
import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.MessageInf;
import com.openbravo.data.loader.Session;
import com.openbravo.format.Formats;
import com.openbravo.pos.cash.CashManagementService;
import com.openbravo.pos.cash.CashManagementServiceImpl;
import com.openbravo.pos.cash.CashRegister;
import com.openbravo.pos.inventory.InventoryService;
import com.openbravo.pos.hardware.PosHardwareManager;
import com.openbravo.pos.spi.hardware.DeviceTicket;
import com.openbravo.pos.ticket.TicketParser;
import com.openbravo.pos.spi.hardware.printer.TicketPrinterException;
import com.openbravo.pos.spi.hardware.scale.ScaleDevice;
import com.openbravo.pos.spi.hardware.scanner.ScannerDevice;
import com.openbravo.pos.scripting.ScriptEngine;
import com.openbravo.pos.scripting.ScriptException;
import com.openbravo.pos.scripting.ScriptFactory;
import com.openbravo.pos.spi.config.BootstrapConfig.DatabaseConfig;
import com.openbravo.pos.spi.hardware.scale.ScaleException;
import java.awt.CardLayout;
import java.awt.ComponentOrientation;
import java.awt.Cursor;
import java.io.*;
import java.sql.SQLException;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.Instant;

/**
 *
 * @author adrianromero
 */
public class ApplicationShell extends JPanel implements AppView {

    private static final Logger LOGGER = Logger.getLogger(ApplicationShell.class.getName());
    private static final long serialVersionUID = 1L;

    private AppProperties appProperties;
    private BootstrapConfig bootstrapConfig;
    private Session session;
    private SystemService systemService;
    @Deprecated
    private DataLogicSystem dlogicSystem;
    private CashManagementService cashManagementService;
    private JournalService activeJournalService = NoOpJournalService.INSTANCE;

    private Properties hostSavedProperties = null;
    private CashRegister activeCash = new CashRegister();
    private String inventoryLocation;

    private ScaleDevice deviceScale;
    private ScannerDevice deviceScanner;
    private DeviceTicket deviceTicket;
    private TicketParser ticketParser;

    private WordspacePanel principalApp = null;
    private AuthenticationPanel mAuthPanel = null;

    private static final String HOST_PROP_KEY_ACTIVECASH = "activecash";
    private static final String HOST_PROP_KEY_LOCATION = "location";

    private String getLineTimer() {
        return Formats.TIME.formatValue(new Date());
    }

    private String getLineDate() {
        return Formats.DATE.formatValue(new Date());
    }

    public ApplicationShell(AppConfig config) {
        initComponents();
        setName("kriolos:app:shell");
        this.bootstrapConfig = config;
        this.appProperties = config;
        remove(topPanel); //Occupie spaces
    }

    public BootstrapConfig getBootstrapConfig() {
        return bootstrapConfig;
    }

    public void initApp() throws BasicException {

        Locale startupLocale = Locale.getDefault();
        applyComponentOrientation(ComponentOrientation.getOrientation(startupLocale));

        showLoginPanel();
    }

    private void setTitlePanel() {

        String customTile = (systemService != null) ? systemService.getResourceAsText("Window.Title") : null;

        appTitleLabel.setText(customTile);
        appTitleLabel.repaint();
    }

    private String getHostPropertyId() {
        return appProperties.getHost() + "/properties";
    }

    private void setInventoryLocation() {
        if (hostSavedProperties == null) {
            return;
        }
        inventoryLocation = hostSavedProperties.getProperty(HOST_PROP_KEY_LOCATION);
        if (inventoryLocation == null) {
            inventoryLocation = "0";
            hostSavedProperties.setProperty(HOST_PROP_KEY_LOCATION, inventoryLocation);
            if (systemService != null) {
                systemService.setResourceAsProperties(getHostPropertyId(), hostSavedProperties);
            }
        }
    }

    private void initPeripheral() {
        deviceTicket = PosHardwareManager.createDeviceTicket(this, appProperties);

        ticketParser = createTicketParser();
        printerStart();

        deviceScale = PosHardwareManager.createDeviceScale(this, appProperties);

        deviceScanner = PosHardwareManager.createDeviceScanner(appProperties);
    }

    private boolean checkActiveCash() {
        try {
            String activeCash = hostSavedProperties.getProperty(HOST_PROP_KEY_ACTIVECASH);
            CashRegister cash = null;

            if (activeCash != null) {
                cash = cashManagementService.getCloseCashByMoney(activeCash);
            }

            if (cash != null && appProperties.getHost().equals(cash.getHost()) && cash.getEndDate() == null) {
                setActiveCash(activeCash, cash.getHostsequence(), cash.getStartDate(), cash.getEndDate());

            } else {

                int currentSequence = cashManagementService.getCloseCashSequenceByHost(appProperties.getHost());

                setActiveCash(UUID.randomUUID().toString(), currentSequence + 1, new Date(), null);

                cash = new CashRegister();
                cash.setMoney(getActiveCashIndex());
                cash.setHost(appProperties.getHost());
                cash.setHostsequence(getActiveCashSequence());
                cash.setStartDate(getActiveCashDateStart());
                cash.setEndDate(getActiveCashDateEnd());

                cashManagementService.addCloseCash(cash);
            }
        }
        catch (BasicException e) {
            MessageInf msg = new MessageInf(MessageInf.SGN_DANGER,
                    AppLocal.getIntString("message.cannotclosecash"), e);
            msg.show(this);
            return true;
        }
        return false;
    }

    private void logStartup() {
        // create the filename
        String sUserPath = AppConfig.getInstance().getAppDataDirectory();

        Instant machineTimestamp = Instant.now();
        String sContent = ""
                + "timestamp: " + machineTimestamp
                + ", appId: " + AppLocal.APP_ID
                + ", appName: " + AppLocal.APP_NAME
                + ", appVersion: " + AppLocal.APP_VERSION
                + ", appDir: " + sUserPath
                + ", host: " + appProperties.getHost()
                + ", hostCash: " + getActiveCashIndex()
                + ", hostCashSeq: " + getActiveCashSequence()
                + ", hostCashStart: " + getActiveCashDateStart()
                + "\n";

        try {
            Files.write(new File(sUserPath, AppLocal.getLogFileName()).toPath(), sContent.getBytes(),
                    StandardOpenOption.APPEND, StandardOpenOption.CREATE);
        }
        catch (IOException ex) {
            LOGGER.log(Level.SEVERE, null, ex);
        }
    }

    private String readDataBaseVersion() {
        try {
            return (systemService != null) ? systemService.findVersion() : null;
        }
        catch (BasicException ed) {
            return null;
        }
    }

    @Override
    public DeviceTicket getDeviceTicket() {
        return deviceTicket;
    }

    @Override
    public Session getSession() {
        return session;
    }

    @Override
    public String getInventoryLocation() {
        return inventoryLocation;
    }

    @Override
    public String getActiveCashIndex() {
        return activeCash.getMoney();
    }

    @Override
    public int getActiveCashSequence() {
        return activeCash.getHostsequence();
    }

    @Override
    public Date getActiveCashDateStart() {
        return activeCash.getStartDate();
    }

    @Override
    public Date getActiveCashDateEnd() {
        return activeCash.getEndDate();
    }

    @Override
    public void setActiveCash(String sIndex, int sequenceNumber, Date startDate, Date endDate) {
        activeCash.setMoney(sIndex);
        activeCash.setHostsequence(sequenceNumber);
        activeCash.setStartDate(startDate);
        activeCash.setEndDate(endDate);

        hostSavedProperties.setProperty(HOST_PROP_KEY_ACTIVECASH, activeCash.getMoney());
        if (systemService != null) {
            systemService.setResourceAsProperties(getHostPropertyId(), hostSavedProperties);
        }
    }

    @Override
    public AppProperties getProperties() {
        return appProperties;
    }

    @Override
    public Object getBean(String beanfactory) throws BeanFactoryException {
        return BeanContainer.getBean(beanfactory, this);
    }

    @Override
    public <T> T getBean(Class<T> beanClass) throws BeanFactoryException {
        return BeanContainer.getBean(beanClass, this);
    }

    @Override
    public void waitCursorBegin() {
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
    }

    @Override
    public void waitCursorEnd() {
        setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
    }

    @Override
    public AppUserView getAppUserView() {
        return principalApp;
    }

    @Override
    public boolean hasPermission(String permission) {
        return Optional.ofNullable(this.getAppUserView())
                .map(i -> i.getUser())
                .map(u -> u.hasPermission(permission))
                .orElse(false);
    }

    private void printerStart() {

        String sresource = (systemService != null) ? systemService.getResourceAsXML("Printer.Start") : null;

        deviceTicket.getDeviceDisplay().writeVisor(AppLocal.APP_NAME, AppLocal.APP_VERSION);

        if (sresource != null) {

            try {
                ScriptEngine script = ScriptFactory.getScriptEngine(ScriptFactory.VELOCITY);
                script.put("appname", AppLocal.APP_NAME);
                script.put("appShortDescription", AppLocal.APP_SHORT_DESCRIPTION);
                String xmlContent = script.eval(sresource).toString();
                ticketParser.printTicket(xmlContent);

            }
            catch (TicketPrinterException | ScriptException ex) {
                LOGGER.log(Level.WARNING, "Print start: ", ex);
            }
        }
    }

    private void showView(String view) {
        CardLayout cl = (CardLayout) (contentContainerPanel.getLayout());
        cl.show(contentContainerPanel, view);
    }

    private void openAppView(AppUser user) {

        LOGGER.log(Level.WARNING, "INFO :: showMainAppPanel");
        if (closeAppView()) {
            activeJournalService = PosLifecycleBootstrap.wire(this);

            principalApp = new WordspacePanel(this, user);

            statusBarSecondPanel.add(principalApp.getNotificator());
            statusBarSecondPanel.revalidate();
            statusBarSecondPanel.repaint();

            String viewID = "_" + principalApp.getUser().getId();
            contentContainerPanel.add(principalApp, viewID);
            showView(viewID);
            contentContainerPanel.revalidate();
            contentContainerPanel.repaint();
            java.awt.Window win = SwingUtilities.getWindowAncestor(this);
            if (win != null) {
                win.repaint();
            }

            principalApp.activate();
        }
    }

    //Release hardware,files,...
    private void releaseResources() {
        closeActiveJournal();
        if (deviceTicket != null) {
            deviceTicket.getDeviceDisplay().clearVisor();
        }
    }

    private void closeActiveJournal() {
        if (activeJournalService != null) {
            try {
                activeJournalService.close();
            } catch (Exception ex) {
                LOGGER.log(Level.WARNING, "Error closing active JournalService", ex);
            }
            activeJournalService = NoOpJournalService.INSTANCE;
        }
    }

    public void tryToClose() {

        if (closeAppView()) {
            if (session != null) {
                try {
                    session.close();
                }
                catch (SQLException ex) {
                    LOGGER.log(Level.WARNING, "", ex);
                }
            }
            java.awt.Window parent = SwingUtilities.getWindowAncestor(this);
            if (parent != null) {
                parent.dispose();
            } else {
                this.setVisible(false);
                this.setEnabled(false);
            }
        }
    }

    @Override
    public boolean closeAppView() {

        BeanContainer.cleanAll();

        releaseResources();

        if (principalApp == null) {
            return true;
        } else if (!principalApp.deactivate()) {
            return false;
        } else {
            statusBarSecondPanel.remove(principalApp.getNotificator());
            statusBarSecondPanel.revalidate();
            statusBarSecondPanel.repaint();

            contentContainerPanel.remove(principalApp);
            principalApp = null;
            showLoginPanel();
            contentContainerPanel.revalidate();
            contentContainerPanel.repaint();
            java.awt.Window win = SwingUtilities.getWindowAncestor(this);
            if (win != null) {
                win.repaint();
            }
            return true;
        }
    }

    private void showLoginPanel() {
        LOGGER.log(Level.INFO, "Showing Authentication Panel");
        if (mAuthPanel == null) {
            mAuthPanel = new AuthenticationPanel(this, (SecurityService) systemService, appProperties, new AuthenticationPanel.AuthListener() {
                @Override
                public void onSucess(AppUser user) {
                    openAppView(user);
                }
            });
            contentContainerPanel.add(mAuthPanel, "login");

            // Auto-activate initial default database if not yet connected
            if (systemService == null && mAuthPanel.getSelectedDatabase() != null) {
                SwingUtilities.invokeLater(() -> mAuthPanel.activateSelectedDatabase());
            }
        } else {
            mAuthPanel.updateUserListState();
            mAuthPanel.revalidate();
            mAuthPanel.repaint();
        }
        showView("login");
        contentContainerPanel.revalidate();
        contentContainerPanel.repaint();
    }

    /**
     * Activates a database asynchronously using a background SwingWorker,
     * reporting real-time progress steps and completing on the Event Dispatch
     * Thread.
     *
     * @param dbConfig The target database configuration to connect to.
     * @param callback Optional callback for real-time progress, success, and
     * error notifications.
     */
    public void activateDatabase(DatabaseConfig dbConfig, DatabaseActivationCallback callback) {
        if (dbConfig == null) {
            if (callback != null) {
                callback.onError(new IllegalArgumentException("DatabaseConfig cannot be null"));
            }
            return;
        }

        LOGGER.log(Level.INFO, "Starting asynchronous database activation for: {0} ({1})",
                new Object[]{dbConfig.name(), dbConfig.url()});
        waitCursorBegin();

        javax.swing.SwingWorker<SystemService, String> worker = new javax.swing.SwingWorker<>() {
            @Override
            protected SystemService doInBackground() throws Exception {
                publish(AppLocal.getIntString("label.database.checkingparams"));
                if (session != null) {
                    try {
                        session.close();
                    }
                    catch (SQLException ex) {
                        LOGGER.log(Level.WARNING, "Error closing previous session: ", ex);
                    }
                }

                // Check for container/managed DataSourceProvider (e.g. Quarkus Agroal)
                Optional<DataSource> managedDs = DataSourceFactory.getDataSource(dbConfig.name())
                        .or(DataSourceFactory::getDataSource);

                if (managedDs.isPresent()) {
                    LOGGER.log(Level.INFO, "Activating database session with managed DataSourceProvider for: {0}", dbConfig.name());
                    session = new Session(managedDs.get());
                } else {
                    AppConfig.testConnection(dbConfig);
                    publish(AppLocal.getIntString("label.database.connectingto", dbConfig.name()));
                    session = new Session(dbConfig.url(), dbConfig.username(), dbConfig.password());
                }

                publish(AppLocal.getIntString("label.database.runningmigrations"));
                com.openbravo.pos.data.DBMigrator.execDBMigration(session);

                publish(AppLocal.getIntString("label.database.initsystemservices"));
                systemService = getBean(SystemService.class);
                if (systemService instanceof BeanFactoryApp) {
                    ((BeanFactoryApp) systemService).init(ApplicationShell.this);
                }
                dlogicSystem = (systemService instanceof DataLogicSystem) ? (DataLogicSystem) systemService : null;
                if (dlogicSystem != null) {
                    dlogicSystem.init(session);
                }

                ApplicationConfigurationService appConfigService = getBean(ApplicationConfigurationService.class);
                appProperties = new ApplicationProperties(appConfigService, bootstrapConfig);
     
                cashManagementService= null;
                cashManagementService = new CashManagementServiceImpl(session);
                hostSavedProperties = systemService.getResourceAsProperties(getHostPropertyId());
                activeJournalService = PosLifecycleBootstrap.wire(ApplicationShell.this);

                publish(AppLocal.getIntString("label.database.initcashinventory"));
                setInventoryLocation();
                if (checkActiveCash()) {
                    throw new BasicException("Failed to verify ActiveCash");
                }

                publish(AppLocal.getIntString("label.database.configinterfaceperipherals"));
                initPeripheral();
                
                
                publish(AppLocal.getIntString("label.database.configstatuspanel"));
                setTitlePanel();
                setStatusBarPanel();
                logStartup();


                return systemService;
            }

            @Override
            protected void process(List<String> chunks) {
                if (chunks != null && !chunks.isEmpty() && callback != null) {
                    callback.onProgress(chunks.get(chunks.size() - 1));
                }
            }

            @Override
            protected void done() {
                try {
                    SystemService ss = get();
                    LOGGER.log(Level.INFO, "Successfully completed activation of database: {0}", dbConfig.name());
                    if (callback != null) {
                        callback.onSuccess(dbConfig, ss);
                    }
                }
                catch (Exception ex) {
                    Throwable cause = (ex instanceof java.util.concurrent.ExecutionException && ex.getCause() != null)
                            ? ex.getCause()
                            : ex;
                    LOGGER.log(Level.WARNING, "Error activating database: " + dbConfig.name(), cause);
                    if (callback != null) {
                        callback.onError(cause);
                    }
                }
                finally {
                    waitCursorEnd();
                }
            }
        };

        worker.execute();
    }

    @Override
    public void switchDatabase() throws BasicException {
        DatabaseConfig dbConfig = (mAuthPanel != null) ? mAuthPanel.getSelectedDatabase() : null;
        if (dbConfig != null) {
            activateDatabase(dbConfig, null);
        } else {
            LOGGER.log(Level.INFO, "No database selected to switch");
        }
    }

    private void setStatusBarPanel() {
        String sWareHouse;

        try {
            InventoryService invService = getBean(InventoryService.class);
            sWareHouse = (invService != null) ? invService.findLocationName(inventoryLocation) : "";
        }
        catch (BasicException e) {
            sWareHouse = "";
        }

        String url;
        try {
            url = session.getURL();
        }
        catch (SQLException e) {
            url = "";
        }
        appInfoLabel.setText("<html>" + appProperties.getHost() + " ;<b>" + AppLocal.getIntString("label.warehouse") + "<b>: " + sWareHouse + "<br>" + url + "</html>");
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the FormEditor.
     */
    private void initComponents() {

        topPanel = new javax.swing.JPanel();
        appTitleLabel = new javax.swing.JLabel();
        appPowerByLabel = new javax.swing.JLabel();
        appTopLabel = new javax.swing.JLabel();
        contentContainerPanel = new javax.swing.JPanel();
        statusBarPanel = new javax.swing.JPanel();
        statusBarFirstPanel = new javax.swing.JPanel();
        appInfoLabel = new javax.swing.JLabel();
        statusBarSecondPanel = new javax.swing.JPanel();
        appExitButton = new javax.swing.JButton();

        setEnabled(false);
        setPreferredSize(new java.awt.Dimension(1024, 768));
        setLayout(new java.awt.BorderLayout());

        topPanel.setName("kriolos:forms:application-shell:top-panel");
        topPanel.setBorder(javax.swing.BorderFactory.createMatteBorder(0, 0, 1, 0, javax.swing.UIManager.getDefaults().getColor("Button.darkShadow")));
        topPanel.setPreferredSize(new java.awt.Dimension(449, 40));
        topPanel.setLayout(new java.awt.BorderLayout());

        appTitleLabel.setName("kriolos:forms:application-shell:title-label");
        appTitleLabel.setFont(new java.awt.Font("Arial", 1, 16));
        appTitleLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        appTitleLabel.setText(AppLocal.getIntString("label.apptitle"));
        appTitleLabel.setEnabled(false);
        topPanel.add(appTitleLabel, java.awt.BorderLayout.CENTER);

        appPowerByLabel.setName("kriolos:forms:application-shell:powered-by-label");
        appPowerByLabel.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        appPowerByLabel.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 5, 0, 5));
        appPowerByLabel.setEnabled(false);
        appPowerByLabel.setHorizontalTextPosition(javax.swing.SwingConstants.RIGHT);
        appPowerByLabel.setMaximumSize(new java.awt.Dimension(180, 34));
        appPowerByLabel.setPreferredSize(new java.awt.Dimension(180, 34));
        topPanel.add(appPowerByLabel, java.awt.BorderLayout.LINE_END);

        appTopLabel.setName("kriolos:forms:application-shell:top-label");
        appTopLabel.setFont(new java.awt.Font("Arial", 1, 16));
        appTopLabel.setForeground(new java.awt.Color(102, 102, 102));
        appTopLabel.setEnabled(false);
        appTopLabel.setPreferredSize(new java.awt.Dimension(180, 34));
        topPanel.add(appTopLabel, java.awt.BorderLayout.LINE_START);

        add(topPanel, java.awt.BorderLayout.NORTH);

        contentContainerPanel.setName("kriolos:forms:application-shell:content-container");
        contentContainerPanel.setLayout(new java.awt.CardLayout());
        add(contentContainerPanel, java.awt.BorderLayout.CENTER);

        statusBarPanel.setName("kriolos:forms:application-shell:status-bar");
        statusBarPanel.setBorder(javax.swing.BorderFactory.createMatteBorder(1, 0, 0, 0, javax.swing.UIManager.getDefaults().getColor("Button.darkShadow")));
        statusBarPanel.setLayout(new javax.swing.BoxLayout(statusBarPanel, javax.swing.BoxLayout.LINE_AXIS));

        statusBarFirstPanel.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT));

        appInfoLabel.setName("kriolos:forms:application-shell:info-label");
        appInfoLabel.setFont(new java.awt.Font("Arial", 0, 11));
        appInfoLabel.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        appInfoLabel.setIcon(new javax.swing.ImageIcon(getClass().getResource("/com/openbravo/images/display.png")));
        appInfoLabel.setText("*Hostname");
        appInfoLabel.setMaximumSize(new java.awt.Dimension(32767, 32767));
        appInfoLabel.setMinimumSize(new java.awt.Dimension(200, 40));
        appInfoLabel.setPreferredSize(new java.awt.Dimension(400, 40));
        statusBarFirstPanel.add(appInfoLabel);

        statusBarPanel.add(statusBarFirstPanel);

        statusBarSecondPanel.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT));

        appExitButton.setName("kriolos:forms:application-shell:exit-button");
        appExitButton.setFont(new java.awt.Font("Arial", 0, 12));
        appExitButton.setIcon(new javax.swing.ImageIcon(getClass().getResource("/com/openbravo/images/exit.png")));
        appExitButton.setText(AppLocal.getIntString("button.exit"));
        appExitButton.setFocusPainted(false);
        appExitButton.setFocusable(false);
        appExitButton.setPreferredSize(new java.awt.Dimension(100, 50));
        appExitButton.setRequestFocusEnabled(false);
        appExitButton.addActionListener(evt -> tryToClose());
        statusBarSecondPanel.add(appExitButton);

        statusBarPanel.add(statusBarSecondPanel);

        add(statusBarPanel, java.awt.BorderLayout.SOUTH);
    }

    javax.swing.JPanel getTopPanel() {
        return topPanel;
    }

    javax.swing.JPanel getContentContainerPanel() {
        return contentContainerPanel;
    }

    javax.swing.JPanel getStatusBarPanel() {
        return statusBarPanel;
    }

    javax.swing.JLabel getAppInfoLabel() {
        return appInfoLabel;
    }

    javax.swing.JButton getAppExitButton() {
        return appExitButton;
    }

    private javax.swing.JButton appExitButton;
    private javax.swing.JLabel appInfoLabel;
    private javax.swing.JLabel appPowerByLabel;
    private javax.swing.JLabel appTitleLabel;
    private javax.swing.JLabel appTopLabel;
    private javax.swing.JPanel contentContainerPanel;
    private javax.swing.JPanel statusBarFirstPanel;
    private javax.swing.JPanel statusBarPanel;
    private javax.swing.JPanel statusBarSecondPanel;
    private javax.swing.JPanel topPanel;

    @Override
    public boolean hasScale() {
        return deviceScale.existsScale();
    }

    @Override
    public Double readWeight() {
        try {
            return deviceScale.readWeight();
        }
        catch (ScaleException ex) {
            return null;
        }
    }

    @Override
    public boolean hasScanner() {
        return deviceScale.existsScale();
    }

}
