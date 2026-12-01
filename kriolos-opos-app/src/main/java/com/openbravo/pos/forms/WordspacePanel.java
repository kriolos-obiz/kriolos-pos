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
package com.openbravo.pos.forms;

import com.openbravo.basic.AppLocal;
import com.openbravo.pos.resources.ResourceService;
import com.openbravo.pos.panels.JPanelView;
import com.openbravo.pos.admin.SecurityService;
import com.openbravo.pos.admin.DataLogicSystem;
import com.openbravo.pos.container.BeanFactoryException;
import com.openbravo.pos.panels.ProcessAction;
import com.openbravo.pos.admin.AppUserPermissionsLoader;
import com.openbravo.pos.admin.AppUserView;
import com.openbravo.pos.admin.AppUser;
import com.openbravo.pos.menu.JRootMenu;
import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.JMessagePanel;
import com.openbravo.data.gui.MessageInf;
import com.openbravo.pos.domain.navigation.MenuHistoryEngine;
import com.openbravo.pos.domain.navigation.NavigationResult;
import com.openbravo.pos.domain.navigation.ScreenRoute;
import com.openbravo.pos.forms.components.ErrorPanel;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.*;

/**
 *
 * @author adrianromero
 */
public class WordspacePanel extends JPanel implements AppUserView {

    private static final Logger LOGGER = Logger.getLogger(WordspacePanel.class.getName());
    private static final long serialVersionUID = 1L;

    private final ApplicationShell appRootPanel;
    private final AppUser appCurrentUser;
    @Deprecated
    private final DataLogicSystem dataLogicSystem;
    private final ResourceService resourceService;
    private final JLabel notificatorLabel;

    private Icon menuOpenIcon;
    private Icon menuCloseIcon;

    private final JRootMenu rootMenu;

    // --- Domain navigation (programmatic — NOT in NetBeans GEN block) ---
    private final MenuHistoryEngine historyEngine = new MenuHistoryEngine();
    private JButton btnNavBack;
    private JButton btnNavForward;

    /**
     * Creates a JPanel
     *
     * @param appview
     * @param appuser
     */
    public WordspacePanel(ApplicationShell appview, AppUser appuser) {

        appRootPanel = appview;
        appCurrentUser = appuser;

        resourceService = appRootPanel.getBean(ResourceService.class);
        dataLogicSystem = (resourceService instanceof DataLogicSystem) ? (DataLogicSystem) resourceService : null;
        SecurityService securityService = appRootPanel.getBean(SecurityService.class);
        AppUserPermissionsLoader aupLoader = new AppUserPermissionsLoader(securityService);
        Set<String> userPermissions = aupLoader.getPermissionsForRole(appCurrentUser.getRole());
        appCurrentUser.fillPermissions(userPermissions);

        initComponents();
        applyComponentOrientation(appRootPanel.getComponentOrientation());
        initDomainAdapters();

        notificatorLabel = new JLabel();
        notificatorLabel.applyComponentOrientation(getComponentOrientation());
        notificatorLabel.setText(appCurrentUser.getName());
        notificatorLabel.setIcon(appCurrentUser.getIcon());

        //MENU SIDE
        menuColapsePanel.add(Box.createVerticalStrut(50), 0);
        menuContainerPanel.getVerticalScrollBar().setPreferredSize(new Dimension(35, 35));
        rootMenu = new JRootMenu(this, this);
        rootMenu.setRootMenu(menuContainerPanel, resourceService);
        setMenuIcon();
        assignMenuButtonIcon();

        //MAIN 
        contentTItlePanel.setVisible(false);
        addView(new JPanel(), "<NULL>");
        showView("<NULL>");

    }

    // =========================================================================
    // Domain adapter wiring — never inside GEN blocks
    // =========================================================================

    /**
     * Programmatically creates and wires the back/forward navigation buttons
     * into the content title bar, then sets {@code .setName()} anchors so the
     * automation module and future web layers can locate them by domain field name.
     *
     * <p>Called immediately after {@code initComponents()} in the constructor.</p>
     */
    private void initDomainAdapters() {
        setName("kriolos:workspace:panel");

        // --- Back button ---
        btnNavBack = new JButton();
        btnNavBack.setName("kriolos:navigation:back");                // Rule 7.2: URN setName anchor
        btnNavBack.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/1leftarrow.png")));
        btnNavBack.setToolTipText(AppLocal.getIntString("tooltip.back"));
        btnNavBack.setEnabled(false);
        btnNavBack.setFocusable(false);
        btnNavBack.setFocusPainted(false);
        btnNavBack.addActionListener(e -> onNavigateBack());

        // --- Forward button ---
        btnNavForward = new JButton();
        btnNavForward.setName("kriolos:navigation:forward");             // Rule 7.2: URN setName anchor
        btnNavForward.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/1rightarrow.png")));
        btnNavForward.setToolTipText(AppLocal.getIntString("tooltip.forward"));
        btnNavForward.setEnabled(false);
        btnNavForward.setFocusable(false);
        btnNavForward.setFocusPainted(false);
        btnNavForward.addActionListener(e -> onNavigateForward());

        // --- Also name the existing title label for automation ---
        contentTitleLabel.setName("kriolos:navigation:title");        // Rule 7.2: URN setName anchor

        // --- Configure title panel layout: Navigation buttons on the LEFT (LINE_START) ---
        contentTItlePanel.removeAll();
        contentTItlePanel.setLayout(new java.awt.BorderLayout(6, 0));
        contentTItlePanel.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createMatteBorder(0, 0, 1, 0, java.awt.Color.darkGray),
                javax.swing.BorderFactory.createEmptyBorder(2, 4, 2, 4)));

        contentTitleLabel.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 4, 0, 0));
        contentTitleLabel.setPreferredSize(null);
        contentTitleLabel.setMaximumSize(null);

        JPanel navButtonsPanel = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEADING, 2, 0));
        navButtonsPanel.setName("kriolos:navigation:buttons-panel");  // Rule 7.2: URN setName anchor
        navButtonsPanel.setOpaque(false);
        navButtonsPanel.add(btnNavBack);
        navButtonsPanel.add(btnNavForward);

        contentTItlePanel.add(navButtonsPanel, java.awt.BorderLayout.LINE_START);
        contentTItlePanel.add(contentTitleLabel, java.awt.BorderLayout.CENTER);
        contentTItlePanel.setVisible(false);                         // hidden until first view loads
    }

    // -------------------------------------------------------------------------
    // Navigation event handlers — called from adapter button listeners
    // -------------------------------------------------------------------------

    private void onNavigateBack() {
        try {
            appRootPanel.waitCursorBegin();
            NavigationResult result = historyEngine.back(this::currentViewCanDeactivate);
            if (result instanceof NavigationResult.Navigated n) {
                JPanelView viewPanel = resolveView(n.target().taskClass());
                displayAndActivateView(viewPanel, n.target().taskClass());
            }
            applyNavigationResult(result);
        } finally {
            appRootPanel.waitCursorEnd();
        }
    }

    private void onNavigateForward() {
        try {
            appRootPanel.waitCursorBegin();
            NavigationResult result = historyEngine.forward(this::currentViewCanDeactivate);
            if (result instanceof NavigationResult.Navigated n) {
                JPanelView viewPanel = resolveView(n.target().taskClass());
                displayAndActivateView(viewPanel, n.target().taskClass());
            }
            applyNavigationResult(result);
        } finally {
            appRootPanel.waitCursorEnd();
        }
    }

    /**
     * Deactivation guard — delegates to the active JPanelView.
     * Returns {@code true} (allow navigation) if no view is active.
     */
    private boolean currentViewCanDeactivate() {
        return rootMenu.getViewManager().deactivateLastView();
    }

    /**
     * Applies the domain NavigationResult to the Swing UI.
     * The domain never touches Swing — this adapter method is the only bridge.
     */
    private void applyNavigationResult(NavigationResult result) {
        if (result instanceof NavigationResult.Navigated n) {
            updateTitleBar(n.target().title());
            btnNavBack.setEnabled(n.canGoBack());
            btnNavForward.setEnabled(n.canGoForward());
        } else if (result instanceof NavigationResult.Blocked) {
            LOGGER.info("Navigation blocked by active view deactivation guard");
        } else if (result instanceof NavigationResult.NoHistory n) {
            LOGGER.fine("No history in direction: " + n.direction());
            if (n.direction() == NavigationResult.Direction.BACK) {
                btnNavBack.setEnabled(false);
            } else if (n.direction() == NavigationResult.Direction.FORWARD) {
                btnNavForward.setEnabled(false);
            }
        }
        // AlreadyCurrent: no-op
    }

    private void updateTitleBar(String title) {
        contentTItlePanel.setVisible(true);
        contentTitleLabel.setText(title != null ? title : "");
    }

    // =========================================================================

    private void setMenuIcon() {
        if (menuColapseButton.getComponentOrientation().isLeftToRight()) {
            menuOpenIcon = new ImageIcon(getClass().getResource(
                    "/com/openbravo/images/menu-right.png"));
            menuCloseIcon = new ImageIcon(getClass().getResource(
                    "/com/openbravo/images/menu-left.png"));
        } else {
            menuOpenIcon = new ImageIcon(getClass().getResource(
                    "/com/openbravo/images/menu-left.png"));
            menuCloseIcon = new ImageIcon(getClass().getResource(
                    "/com/openbravo/images/menu-right.png"));
        }
    }

    private void assignMenuButtonIcon() {
        menuColapseButton.setIcon(menuContainerPanel.isVisible() ? menuCloseIcon : menuOpenIcon);
    }

    private void setMenuVisible(boolean value) {

        menuContainerPanel.setVisible(value);
        assignMenuButtonIcon();
        revalidate();
    }

    public JComponent getNotificator() {
        return notificatorLabel;
    }

    public void activate() {

        setMenuVisible(getBounds().width > 800);
        rootMenu.getViewManager().resetActionfirst();
    }

    public boolean deactivate() {
        if (rootMenu.getViewManager().deactivateLastView()) {
            showView("<NULL>");
            contentTItlePanel.setVisible(false);
            historyEngine.reset();
            btnNavBack.setEnabled(false);
            btnNavForward.setEnabled(false);
            return true;
        } else {
            return false;
        }
    }

    @Override
    public void exitToLogin() {
        appRootPanel.closeAppView();
    }

    private void addView(JComponent component, String sView) {
        contentContainerPanel.add(component, sView);
    }

    private void showView(String sView) {
        CardLayout cl = (CardLayout) (contentContainerPanel.getLayout());
        cl.show(contentContainerPanel, sView);
    }

    private JPanelView resolveView(String sTaskClass) {
        JPanelView viewPanel = rootMenu.getViewManager().getCreatedViews().get(sTaskClass);
        if (viewPanel == null) {
            viewPanel = rootMenu.getViewManager().getPreparedViews().get(sTaskClass);
            if (viewPanel == null) {
                try {
                    viewPanel = (JPanelView) appRootPanel.getBean(sTaskClass);
                } catch (BeanFactoryException e) {
                    LOGGER.log(Level.SEVERE, "Exception on get a JPanelView Bean for class: " + sTaskClass, e);
                    viewPanel = new ErrorPanel(appRootPanel, e);
                }
            }
            rootMenu.getViewManager().getCreatedViews().put(sTaskClass, viewPanel);
        }
        return viewPanel;
    }

    private void displayAndActivateView(JPanelView viewPanel, String sTaskClass) {
        viewPanel.getComponent().applyComponentOrientation(getComponentOrientation());
        addView(viewPanel.getComponent(), sTaskClass);
        showView(sTaskClass);
        LOGGER.info("Call 'activate' on class: " + sTaskClass);
        try {
            viewPanel.activate();
            rootMenu.getViewManager().setLastView(viewPanel);
        } catch (BasicException e) {
            LOGGER.log(Level.SEVERE, "Exception on activate class: " + sTaskClass, e);
            JMessagePanel.showMessage(this,
                    new MessageInf(MessageInf.SGN_WARNING,
                            AppLocal.getIntString("message.notactive"), e));
        }
        setMenuVisible(getBounds().width > 800);
    }

    @Override
    public AppUser getUser() {
        return appCurrentUser;
    }

    @Override
    public void showTask(String sTaskClass) {

        LOGGER.info("Show View for class: " + sTaskClass);
        try {
            appRootPanel.waitCursorBegin();

            if (appCurrentUser.hasPermission(sTaskClass)) {

                JPanelView viewPanel = resolveView(sTaskClass);

                if (!rootMenu.getViewManager().checkIfLastView(viewPanel)) {

                    // --- Domain: push new route into history engine ---
                    String sTitle = viewPanel.getTitle();
                    ScreenRoute targetRoute = new ScreenRoute(sTaskClass, sTitle == null ? "" : sTitle);
                    NavigationResult navResult = historyEngine.navigate(
                            targetRoute,
                            this::currentViewCanDeactivate);

                    if (navResult instanceof NavigationResult.Blocked) {
                        LOGGER.info("showTask blocked by active view deactivation guard for: " + sTaskClass);
                        return;
                    }

                    displayAndActivateView(viewPanel, sTaskClass);

                    // Apply title bar and button states from domain result
                    applyNavigationResult(navResult);
                } else {
                    LOGGER.log(Level.INFO, "Already open: " + sTaskClass + ", Instance: " + viewPanel);
                }
            } else {

                LOGGER.log(Level.INFO, "NO PERMISSION on call class: : " + sTaskClass);
                JMessagePanel.showMessage(this,
                        new MessageInf(MessageInf.SGN_WARNING,
                                AppLocal.getIntString("message.notpermissions"), "<html>"+sTaskClass));
            }
            appRootPanel.waitCursorEnd();
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Exception on show class: " + sTaskClass, e);
            JMessagePanel.showMessage(this,
                    new MessageInf(MessageInf.SGN_WARNING,
                            AppLocal.getIntString("message.notactive"), e));
        }
    }

    @Override
    public void executeTask(String sTaskClass) {

        appRootPanel.waitCursorBegin();

        if (appCurrentUser.hasPermission(sTaskClass)) {
            try {
                ProcessAction myProcess = (ProcessAction) appRootPanel.getBean(sTaskClass);

                try {
                    MessageInf m = myProcess.execute();
                    if (m != null) {
                        JMessagePanel.showMessage(WordspacePanel.this, m);
                    }
                } catch (BasicException eb) {
                    JMessagePanel.showMessage(WordspacePanel.this, new MessageInf(eb));
                }
            } catch (BeanFactoryException e) {
                JMessagePanel.showMessage(WordspacePanel.this,
                        new MessageInf(MessageInf.SGN_WARNING,
                                AppLocal.getIntString("label.LoadError"), e));
            }
        } else {
            JMessagePanel.showMessage(WordspacePanel.this,
                    new MessageInf(MessageInf.SGN_WARNING,
                            AppLocal.getIntString("message.notpermissions")));
        }
        appRootPanel.waitCursorEnd();
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    private void initComponents() {

        sideMenuPanel = new javax.swing.JPanel();
        menuContainerPanel = new javax.swing.JScrollPane();
        menuColapsePanel = new javax.swing.JPanel();
        menuColapseButton = new javax.swing.JButton();
        contentAreaPanel = new javax.swing.JPanel();
        contentTItlePanel = new javax.swing.JPanel();
        contentTitleLabel = new javax.swing.JLabel();
        contentContainerPanel = new javax.swing.JPanel();

        setName("kriolos:forms:wordspace-panel");
        setFont(new java.awt.Font("Arial", 0, 14));
        setLayout(new java.awt.BorderLayout());

        sideMenuPanel.setName("kriolos:forms:wordspace-panel:side-menu");
        sideMenuPanel.setLayout(new java.awt.BorderLayout());

        menuContainerPanel.setName("kriolos:forms:wordspace-panel:menu-container");
        menuContainerPanel.setBackground(new java.awt.Color(102, 102, 102));
        menuContainerPanel.setBorder(null);
        menuContainerPanel.setFont(new java.awt.Font("Arial", 0, 14));
        menuContainerPanel.setPreferredSize(new java.awt.Dimension(250, 2));
        sideMenuPanel.add(menuContainerPanel, java.awt.BorderLayout.LINE_START);

        menuColapsePanel.setName("kriolos:forms:wordspace-panel:menu-collapse-panel");
        menuColapsePanel.setFont(new java.awt.Font("Arial", 0, 12));
        menuColapsePanel.setPreferredSize(new java.awt.Dimension(45, 45));

        menuColapseButton.setName("kriolos:forms:wordspace-panel:menu-collapse-button");
        menuColapseButton.setIcon(new javax.swing.ImageIcon(getClass().getResource("/com/openbravo/images/menu-left.png")));
        menuColapseButton.setToolTipText(AppLocal.getIntString("tooltip.menu"));
        menuColapseButton.setFocusPainted(false);
        menuColapseButton.setFocusable(false);
        menuColapseButton.setIconTextGap(0);
        menuColapseButton.setMargin(new java.awt.Insets(10, 2, 10, 2));
        menuColapseButton.setMaximumSize(new java.awt.Dimension(45, 32224661));
        menuColapseButton.setMinimumSize(new java.awt.Dimension(32, 32));
        menuColapseButton.setPreferredSize(new java.awt.Dimension(36, 45));
        menuColapseButton.setRequestFocusEnabled(false);
        menuColapseButton.addActionListener(evt -> setMenuVisible(!menuContainerPanel.isVisible()));

        javax.swing.GroupLayout menuColapsePanelLayout = new javax.swing.GroupLayout(menuColapsePanel);
        menuColapsePanel.setLayout(menuColapsePanelLayout);
        menuColapsePanelLayout.setHorizontalGroup(
            menuColapsePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, menuColapsePanelLayout.createSequentialGroup()
                .addGap(0, 0, 0)
                .addComponent(menuColapseButton, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );
        menuColapsePanelLayout.setVerticalGroup(
            menuColapsePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(menuColapsePanelLayout.createSequentialGroup()
                .addContainerGap(88, Short.MAX_VALUE)
                .addComponent(menuColapseButton, javax.swing.GroupLayout.DEFAULT_SIZE, 33, Short.MAX_VALUE)
                .addContainerGap(188, Short.MAX_VALUE))
        );

        sideMenuPanel.add(menuColapsePanel, java.awt.BorderLayout.LINE_END);

        add(sideMenuPanel, java.awt.BorderLayout.LINE_START);

        contentAreaPanel.setName("kriolos:forms:wordspace-panel:content-area");
        contentAreaPanel.setPreferredSize(new java.awt.Dimension(200, 40));
        contentAreaPanel.setLayout(new java.awt.BorderLayout());

        contentTItlePanel.setName("kriolos:forms:wordspace-panel:content-title-panel");
        contentTItlePanel.setLayout(new java.awt.BorderLayout());

        contentTitleLabel.setName("kriolos:forms:wordspace-panel:content-title-label");
        contentTitleLabel.setFont(new java.awt.Font("Arial", 1, 14));
        contentTitleLabel.setForeground(new java.awt.Color(0, 168, 223));
        contentTitleLabel.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 0, 1, 0, java.awt.Color.darkGray), javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10)));
        contentTitleLabel.setMaximumSize(new java.awt.Dimension(100, 35));
        contentTitleLabel.setMinimumSize(new java.awt.Dimension(30, 25));
        contentTitleLabel.setPreferredSize(new java.awt.Dimension(100, 35));
        contentTItlePanel.add(contentTitleLabel, java.awt.BorderLayout.NORTH);

        contentAreaPanel.add(contentTItlePanel, java.awt.BorderLayout.NORTH);

        contentContainerPanel.setName("kriolos:forms:wordspace-panel:content-container");
        contentContainerPanel.setFont(new java.awt.Font("Arial", 0, 14));
        contentContainerPanel.setLayout(new java.awt.CardLayout());
        contentAreaPanel.add(contentContainerPanel, java.awt.BorderLayout.CENTER);

        add(contentAreaPanel, java.awt.BorderLayout.CENTER);
    }

    javax.swing.JPanel getSideMenuPanel() {
        return sideMenuPanel;
    }

    javax.swing.JScrollPane getMenuContainerPanel() {
        return menuContainerPanel;
    }

    javax.swing.JButton getMenuColapseButton() {
        return menuColapseButton;
    }

    javax.swing.JLabel getContentTitleLabel() {
        return contentTitleLabel;
    }

    javax.swing.JPanel getContentContainerPanel() {
        return contentContainerPanel;
    }

    private javax.swing.JPanel contentAreaPanel;
    private javax.swing.JPanel contentContainerPanel;
    private javax.swing.JPanel contentTItlePanel;
    private javax.swing.JLabel contentTitleLabel;
    private javax.swing.JButton menuColapseButton;
    private javax.swing.JPanel menuColapsePanel;
    private javax.swing.JScrollPane menuContainerPanel;
    private javax.swing.JPanel sideMenuPanel;

}
