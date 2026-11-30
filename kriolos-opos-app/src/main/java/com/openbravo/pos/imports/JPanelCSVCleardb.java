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

package com.openbravo.pos.imports;

import com.openbravo.basic.AppLocal;
import com.openbravo.basic.BasicException;
import com.openbravo.pos.panels.AppView;
import com.openbravo.pos.panels.JPanelView;
import com.openbravo.pos.spi.config.AppProperties;
import com.openbravo.util.AltEncrypter;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.io.Serial;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Programmatic Swing panel for clearing the CSVImport staging table.
 */
public class JPanelCSVCleardb extends JPanel implements JPanelView {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final Logger LOGGER = Logger.getLogger(JPanelCSVCleardb.class.getName());

    private Connection con;
    private Statement stmt;
    private String SQL;
    private final AppProperties config;

    // UI Components
    private JLabel jLabel1;
    private JTextPane jMessageBox;
    private JScrollPane jScrollPane1;
    private JCheckBox jEnableButton;
    private JButton jBtnCleardb;

    public JPanelCSVCleardb(AppView oApp) {
        this(oApp != null ? oApp.getProperties() : null);
    }

    public JPanelCSVCleardb(AppProperties props) {
        this.config = props;
        initComponents();
        initDomainAdapters();

        jMessageBox.setText("Performing this action, will clear all "
                + "data in the CSVImport table. \n\n"
                + "It is recommended that this is performed before "
                + "running a new import. \n");
    }

    private void initDomainAdapters() {
        setName("kriolos:imports:csv-cleardb-panel");
        jMessageBox.setName("kriolos:imports:txt-message");
        jEnableButton.setName("kriolos:imports:chk-enable-clear");
        jBtnCleardb.setName("kriolos:imports:btn-clear-db");
    }

    @Override
    public String getTitle() {
        return AppLocal.getIntString("Menu.CSVReset");
    }

    @Override
    public JComponent getComponent() {
        return this;
    }

    @Override
    public void activate() throws BasicException {
        if (config == null) {
            return;
        }
        String db_user = config.getProperty("db.user");
        String db_url = config.getProperty("db.URL");
        String db_password = config.getProperty("db.password");

        if (db_user != null && db_password != null && db_password.startsWith("crypt:")) {
            var cypher = new AltEncrypter("cypherkey" + db_user);
            db_password = cypher.decrypt(db_password.substring(6));
        }
        try {
            con = DriverManager.getConnection(db_url, db_user, db_password);
            stmt = con.createStatement();
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Unable to open CSVImport clear connection", e);
        }
    }

    @Override
    public boolean deactivate() {
        try {
            if (stmt != null) {
                stmt.close();
            }
            if (con != null) {
                con.close();
            }
        } catch (Exception e) {
            LOGGER.log(Level.FINE, "Error closing CSVImport connection", e);
        }
        return true;
    }

    private void initComponents() {
        setPreferredSize(new Dimension(450, 240));
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        jLabel1 = new JLabel(AppLocal.getIntString("label.csvresetimport"));
        jLabel1.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel1.setPreferredSize(new Dimension(250, 30));
        add(jLabel1, BorderLayout.NORTH);

        jMessageBox = new JTextPane();
        jMessageBox.setEditable(false);
        jMessageBox.setFont(new Font("Arial", Font.PLAIN, 14));
        jScrollPane1 = new JScrollPane(jMessageBox);
        jScrollPane1.setPreferredSize(new Dimension(400, 127));
        add(jScrollPane1, BorderLayout.CENTER);

        var actionsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));

        jEnableButton = new JCheckBox(AppLocal.getIntString("label.csvenableclear"));
        jEnableButton.setFont(new Font("Arial", Font.PLAIN, 14));
        jEnableButton.setPreferredSize(new Dimension(200, 45));
        jEnableButton.addChangeListener(e -> jBtnCleardb.setEnabled(jEnableButton.isSelected()));
        actionsPanel.add(jEnableButton);

        jBtnCleardb = new JButton();
        jBtnCleardb.setFont(new Font("Arial", Font.PLAIN, 12));
        var deleteIcon = getClass().getResource("/com/openbravo/images/sale_delete.png");
        if (deleteIcon != null) {
            jBtnCleardb.setIcon(new ImageIcon(deleteIcon));
        }
        jBtnCleardb.setText(AppLocal.getIntString("label.clearimport"));
        jBtnCleardb.setActionCommand(AppLocal.getIntString("button.exit"));
        jBtnCleardb.setEnabled(false);
        jBtnCleardb.setPreferredSize(new Dimension(218, 45));
        jBtnCleardb.addActionListener(this::jBtnCleardbActionPerformed);
        actionsPanel.add(jBtnCleardb);

        add(actionsPanel, BorderLayout.SOUTH);
    }

    private void jBtnCleardbActionPerformed(ActionEvent evt) {
        if (stmt == null) {
            return;
        }
        SQL = "DELETE FROM csvimport";
        try {
            stmt.executeUpdate(SQL);
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Failed to clear csvimport table", e);
        }
    }

    // Component Getters for Automation & Testing
    public JTextPane getMessageBox() {
        return jMessageBox;
    }

    public JCheckBox getChkEnableClear() {
        return jEnableButton;
    }

    public JButton getBtnClearDb() {
        return jBtnCleardb;
    }
}
