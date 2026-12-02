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

package com.openbravo.pos.admin;

import com.openbravo.basic.BasicException;
import com.openbravo.beans.JPasswordPanel;
import com.openbravo.data.gui.ComboBoxValModel;
import com.openbravo.data.loader.SentenceList;
import com.openbravo.data.user.*;
import com.openbravo.format.Formats;
import com.openbravo.basic.AppLocal;
import com.openbravo.pos.panels.AppView;
import com.openbravo.ui.data.binding.SwingBinder;
import com.openbravo.util.Hashcypher;
import com.openbravo.util.StringUtils;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.UUID;
import javax.swing.*;

/**
 *
 * @author adrianromero
 */
public class PeopleView extends JPanel implements EditorRecord<PeopleInfo> {

    private static final long serialVersionUID = 1L;
    private static final System.Logger LOGGER = System.getLogger(PeopleView.class.getName());
    
    private String m_oId;
    private String m_sPassword;
    
    private final DirtyManager m_Dirty;
    private SwingBinder<PeopleInfo> binder;
    
    private final SentenceList<RoleInfo> m_sentrole;
    private ComboBoxValModel<RoleInfo> m_RoleModel;  
    
    private final ComboBoxValModel<String> m_ReasonModel;        

    /**
     * Headless constructor for testing without active AppView or PeopleService.
     *
     * @param dirty Dirty manager
     */
    public PeopleView(DirtyManager dirty) {
        this((PeopleService) null, dirty);
    }

    /**
     * Creates new form PeopleEditor using application view context.
     *
     * @param app Application view context
     * @param dirty Dirty manager
     */
    public PeopleView(AppView app, DirtyManager dirty) {
        this(app != null ? app.getBean(PeopleService.class) : null, dirty);
    }
    
    /**
     * Creates new form PeopleEditor using domain service port.
     *
     * @param peopleService Domain service port for user/role queries
     * @param dirty Dirty manager
     */
    public PeopleView(PeopleService peopleService, DirtyManager dirty) {

        initComponents();
                
        // El modelo de roles
        m_sentrole = peopleService != null ? peopleService.getRolesList() : null;
        m_RoleModel = new ComboBoxValModel<>();
        m_jRole.setModel(m_RoleModel);
        
        m_Dirty = dirty;
        if (dirty != null) {
            m_jName.getDocument().addDocumentListener(dirty);
            m_jRole.addActionListener(dirty);
            m_jVisible.addActionListener(dirty);
            m_jImage.addPropertyChangeListener("image", dirty);
            m_jcard.getDocument().addDocumentListener(dirty);
        }

        m_ReasonModel = new ComboBoxValModel<>();
        m_ReasonModel.add(AppLocal.getIntString("cboption.generate"));
        m_ReasonModel.add(AppLocal.getIntString("cboption.clear"));              
        /*IBUTTON DISABLE 
        m_ReasonModel.add(AppLocal.getIntString("cboption.iButton"));  
        */
        
        webCBSecurity.setModel(m_ReasonModel);
        
        initValidator();
        cleanFields();
        disableFields();
    }

    private void initValidator() {
        binder = new SwingBinder<>(new PeopleInfo(null, null));

        // Mandatory User Name
        binder.forField(m_jName)
                .asRequired(AppLocal.getIntString("validation.required", AppLocal.getIntString("label.peoplenamem")))
                .bind(PeopleInfo::getName, PeopleInfo::setName);

        // Active / Visible CheckBox
        binder.forField(m_jVisible)
                .bind(PeopleInfo::isVisible, PeopleInfo::setVisible);

        // Card ID
        binder.forField(m_jcard)
                .bind(p -> p != null && p.getCard() != null ? p.getCard() : "", PeopleInfo::setCard);

        binder.addStatusChangeListener(() -> {
            if (m_Dirty != null) {
                m_Dirty.setDirty(true);
            }
        });
    }

    public boolean isFormValid() {
        return binder == null || binder.validate();
    }

    public boolean isDataValid() {
        return isFormValid();
    }

    public SwingBinder<PeopleInfo> getBinder() {
        return binder;
    }

    JTextField getNameField() {
        return m_jName;
    }

    JTextField getCardField() {
        return m_jcard;
    }

    JCheckBox getVisibleCheckBox() {
        return m_jVisible;
    }

    JComboBox<RoleInfo> getRoleComboBox() {
        return m_jRole;
    }

    /**
     * @deprecated Use {@link #PeopleView(PeopleService, DirtyManager)} instead.
     */
    @Deprecated
    public PeopleView(DataLogicAdmin dlAdmin, DirtyManager dirty) {
        this((PeopleService) dlAdmin, dirty);
    }

    private void cleanFields(){
        m_oId = null;
        m_sPassword = null;
        if (binder != null) {
            binder.clear();
        } else {
            m_jName.setText(null);
            m_jVisible.setSelected(false);
            m_jcard.setText(null);
        }
        m_RoleModel.setSelectedKey(null);
        m_jImage.setImage(null);
    }
    private void disableFields(){
        m_jName.setEnabled(false);
        m_jRole.setEnabled(false);
        m_jVisible.setEnabled(false);
        m_jcard.setEnabled(false);
        m_jImage.setEnabled(false);
        jButton1.setEnabled(false);
        webCBSecurity.setEnabled(false);
    }
    
    private void enableFields(){
        m_jName.setEnabled(true);
        m_jRole.setEnabled(true);
        m_jVisible.setEnabled(true);
        m_jcard.setEnabled(true);
        m_jImage.setEnabled(true);
        jButton1.setEnabled(true);
        webCBSecurity.setEnabled(true);
    }
    
    
    @Override
    public void writeValueEOF() {
        cleanFields();
        disableFields();
    }
    
    /**
     *
     */
    @Override
    public void writeValueInsert() {
        cleanFields();
        m_oId = UUID.randomUUID().toString();
        m_jVisible.setSelected(true);
        enableFields();        
    }
    
    /**
     *
     * @param value
     */
    @Override
    public void writeValueDelete(PeopleInfo people) {
        if (people == null) {
            writeValueEOF();
            return;
        }
        m_oId = people.getId();
        m_sPassword = people.getPassword();
        if (binder != null) {
            binder.readBean(people);
        } else {
            m_jName.setText(people.getName());
            m_jVisible.setSelected(people.isVisible());
            m_jcard.setText(people.getCard());
        }
        m_RoleModel.setSelectedKey(people.getRole());
        m_jImage.setImage(people.getImage());
        
        disableFields();
    }

    /**
     *
     * @param people
     */
    @Override
    public void writeValueEdit(PeopleInfo people) {
        if (people == null) {
            writeValueEOF();
            return;
        }
        m_oId = people.getId();
        m_sPassword = people.getPassword();
        if (binder != null) {
            binder.readBean(people);
        } else {
            m_jName.setText(people.getName());
            m_jVisible.setSelected(people.isVisible());
            m_jcard.setText(people.getCard());
        }
        m_RoleModel.setSelectedKey(people.getRole());
        m_jImage.setImage(people.getImage());
        
        if (m_jcard.getText() != null && m_jcard.getText().length() == 16) {
            jLblCardID.setText(AppLocal.getIntString("label.ibutton"));
        } else {
            jLblCardID.setText(AppLocal.getIntString("label.card"));            
        }

        enableFields();          
    }
    
    /**
     *
     * @return
     * @throws BasicException
     */
    @Override
    public PeopleInfo createValue() throws BasicException {
        PeopleInfo people = new PeopleInfo(
            m_oId == null ? UUID.randomUUID().toString() : m_oId,
            m_jName.getText() != null ? m_jName.getText() : "",
            m_sPassword,
            (String) m_RoleModel.getSelectedKey(),
            m_jVisible.isSelected(),
            m_jcard.getText() != null ? m_jcard.getText() : "",
            m_jImage.getImage()
        );
        if (binder != null) {
            try {
                binder.writeBean(people);
            } catch (SwingBinder.ValidationException ex) {
                LOGGER.log(System.Logger.Level.WARNING, "Validation in createValue: " + ex.getMessage());
            }
        }
        if (people.getName() == null) {
            people.setName(m_jName.getText() != null ? m_jName.getText() : "");
        }
        if (people.getCard() == null) {
            people.setCard(m_jcard.getText() != null ? m_jcard.getText() : "");
        }
        return people;
    }

    /**
     *
     * @return
     */
    @Override
    public Component getComponent() {
        return this;
    }

    /**
     *
     * @throws BasicException
     */
    public void activate() throws BasicException {
        if (m_sentrole != null) {
            m_RoleModel = new ComboBoxValModel<>(m_sentrole.list());
            m_jRole.setModel(m_RoleModel);
        }
    }
    
   
    /**
     *
     */
    @Override
    public void refresh() {
    }
     
    /** This method is called from within the constructor to
     * initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is
     * always regenerated by the Form Editor.
     */
    private JPanel generalPanel;
    private JPanel imagePanel;
    private JButton jButton1;
    private JLabel jLabel1;
    private JLabel jLabel2;
    private JLabel jLabel3;
    private JLabel jLabel6;
    private JLabel jLblCardID;
    private JTabbedPane jTabbedPane1;
    private com.openbravo.data.gui.JImageEditor m_jImage;
    private JTextField m_jName;
    private JComboBox<RoleInfo> m_jRole;
    private JCheckBox m_jVisible;
    private JTextField m_jcard;
    private JComboBox<String> webCBSecurity;

    JTabbedPane getTabbedPane() {
        return jTabbedPane1;
    }

    JButton getPasswordButton() {
        return jButton1;
    }

    private void initComponents() {
        jTabbedPane1 = new JTabbedPane();
        generalPanel = new JPanel();
        jLabel1 = new JLabel();
        m_jName = new JTextField();
        m_jVisible = new JCheckBox();
        jLabel3 = new JLabel();
        jButton1 = new JButton();
        m_jRole = new JComboBox<>();
        jLabel2 = new JLabel();
        m_jcard = new JTextField();
        jLblCardID = new JLabel();
        webCBSecurity = new JComboBox<>();
        jLabel6 = new JLabel();
        imagePanel = new JPanel();
        m_jImage = new com.openbravo.data.gui.JImageEditor();

        setName("kriolos:admin:people-view");
        setFont(new Font("Arial", Font.PLAIN, 12));
        setPreferredSize(new Dimension(500, 500));

        jTabbedPane1.setName("kriolos:admin:people-tabs");
        jTabbedPane1.setMinimumSize(new Dimension(480, 320));
        jTabbedPane1.setPreferredSize(new Dimension(650, 300));

        jLabel1.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel1.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/info.png")));
        jLabel1.setText(AppLocal.getIntString("label.peoplenamem"));
        jLabel1.setPreferredSize(new Dimension(110, 30));
        jLabel1.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent evt) {
                onNameLabelClicked(evt);
            }
        });

        m_jName.setName("kriolos:admin:people-name");
        m_jName.setFont(new Font("Arial", Font.PLAIN, 14));
        m_jName.setPreferredSize(new Dimension(0, 30));

        m_jVisible.setName("kriolos:admin:people-visible");
        m_jVisible.setFont(new Font("Arial", Font.PLAIN, 12));
        m_jVisible.setPreferredSize(new Dimension(0, 30));

        jLabel3.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel3.setText(AppLocal.getIntString("label.peoplevisible"));
        jLabel3.setPreferredSize(new Dimension(110, 30));

        jButton1.setName("kriolos:admin:people-password-button");
        jButton1.setFont(new Font("Arial", Font.PLAIN, 14));
        jButton1.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/password.png")));
        jButton1.setText(AppLocal.getIntString("button.peoplepassword"));
        jButton1.setToolTipText("");
        jButton1.setPreferredSize(new Dimension(80, 45));
        jButton1.addActionListener(evt -> onChangePassword());

        m_jRole.setName("kriolos:admin:people-role");
        m_jRole.setFont(new Font("Arial", Font.PLAIN, 14));
        m_jRole.setPreferredSize(new Dimension(0, 30));

        jLabel2.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel2.setText(AppLocal.getIntString("label.rolem"));
        jLabel2.setPreferredSize(new Dimension(110, 30));

        m_jcard.setName("kriolos:admin:people-card");
        m_jcard.setFont(new Font("Arial", Font.PLAIN, 14));
        m_jcard.setPreferredSize(new Dimension(0, 30));

        jLblCardID.setFont(new Font("Arial", Font.PLAIN, 14));
        jLblCardID.setText(AppLocal.getIntString("label.card"));
        jLblCardID.setPreferredSize(new Dimension(110, 30));

        webCBSecurity.setName("kriolos:admin:people-security-combo");
        webCBSecurity.setFont(new Font("Arial", Font.PLAIN, 14));
        webCBSecurity.setModel(new DefaultComboBoxModel<>(new String[]{"Generate new key", "Delete exisitng key", "Use iButton ID"}));
        webCBSecurity.setSelectedIndex(0);
        webCBSecurity.setToolTipText(AppLocal.getIntString("tooltip.peoplesecurity"));
        webCBSecurity.setPreferredSize(new Dimension(140, 45));
        webCBSecurity.addActionListener(evt -> onSecurityAction());

        jLabel6.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel6.setText(AppLocal.getIntString("label.Password"));
        jLabel6.setPreferredSize(new Dimension(110, 30));

        GroupLayout generalPanelLayout = new GroupLayout(generalPanel);
        generalPanel.setLayout(generalPanelLayout);
        generalPanelLayout.setHorizontalGroup(
                generalPanelLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGap(0, 650, Short.MAX_VALUE)
                        .addGroup(generalPanelLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                .addGroup(generalPanelLayout.createSequentialGroup()
                                        .addContainerGap()
                                        .addGroup(generalPanelLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                                .addGroup(generalPanelLayout.createSequentialGroup()
                                                        .addComponent(jLabel3, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                        .addGap(18, 18, 18)
                                                        .addComponent(m_jVisible, GroupLayout.PREFERRED_SIZE, 207, GroupLayout.PREFERRED_SIZE))
                                                .addGroup(generalPanelLayout.createSequentialGroup()
                                                        .addComponent(jLabel2, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                        .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                                        .addComponent(m_jRole, GroupLayout.PREFERRED_SIZE, 180, GroupLayout.PREFERRED_SIZE))
                                                .addGroup(generalPanelLayout.createSequentialGroup()
                                                        .addComponent(jLblCardID, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                        .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                                        .addComponent(m_jcard, GroupLayout.PREFERRED_SIZE, 180, GroupLayout.PREFERRED_SIZE)
                                                        .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                                        .addComponent(webCBSecurity, 0, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                                .addGroup(generalPanelLayout.createSequentialGroup()
                                                        .addGroup(generalPanelLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                                                .addComponent(jLabel1, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                                .addComponent(jLabel6, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                                        .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                                        .addGroup(generalPanelLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                                                .addComponent(jButton1, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                                .addComponent(m_jName, GroupLayout.PREFERRED_SIZE, 180, GroupLayout.PREFERRED_SIZE))))
                                        .addContainerGap(GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
        );
        generalPanelLayout.setVerticalGroup(
                generalPanelLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGap(0, 267, Short.MAX_VALUE)
                        .addGroup(generalPanelLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                .addGroup(generalPanelLayout.createSequentialGroup()
                                        .addContainerGap()
                                        .addGroup(generalPanelLayout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                                .addComponent(jLabel1, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                .addComponent(m_jName, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                        .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                        .addGroup(generalPanelLayout.createParallelGroup(GroupLayout.Alignment.CENTER)
                                                .addComponent(jLabel6, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                .addComponent(jButton1, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                        .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                        .addGroup(generalPanelLayout.createParallelGroup(GroupLayout.Alignment.CENTER)
                                                .addComponent(jLblCardID, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                .addComponent(m_jcard, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                .addComponent(webCBSecurity, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                        .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                        .addGroup(generalPanelLayout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                                .addComponent(jLabel2, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                .addComponent(m_jRole, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                        .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                        .addGroup(generalPanelLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                                .addComponent(jLabel3, GroupLayout.PREFERRED_SIZE, 25, GroupLayout.PREFERRED_SIZE)
                                                .addComponent(m_jVisible, GroupLayout.PREFERRED_SIZE, 25, GroupLayout.PREFERRED_SIZE))
                                        .addContainerGap(35, Short.MAX_VALUE)))
        );

        jTabbedPane1.addTab(AppLocal.getIntString("label.general"), generalPanel);

        m_jImage.setName("kriolos:admin:people-image");
        m_jImage.setFont(new Font("Arial", Font.PLAIN, 12));
        m_jImage.setPreferredSize(new Dimension(300, 250));

        GroupLayout imagePanelLayout = new GroupLayout(imagePanel);
        imagePanel.setLayout(imagePanelLayout);
        imagePanelLayout.setHorizontalGroup(
                imagePanelLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(imagePanelLayout.createSequentialGroup()
                                .addContainerGap()
                                .addComponent(m_jImage, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addContainerGap())
        );
        imagePanelLayout.setVerticalGroup(
                imagePanelLayout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(imagePanelLayout.createSequentialGroup()
                                .addContainerGap()
                                .addComponent(m_jImage, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addContainerGap())
        );

        jTabbedPane1.addTab(AppLocal.getIntString("label.peopleimage"), imagePanel);

        GroupLayout layout = new GroupLayout(this);
        setLayout(layout);
        layout.setHorizontalGroup(
                layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addComponent(jTabbedPane1, GroupLayout.Alignment.TRAILING, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
                layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addContainerGap()
                                .addComponent(jTabbedPane1, GroupLayout.DEFAULT_SIZE, 488, Short.MAX_VALUE)
                                .addContainerGap())
        );
    }

    private void onChangePassword() {
        String sNewPassword = JPasswordPanel.changePassword(this);
        if (sNewPassword != null) {
            m_sPassword = sNewPassword;
            m_Dirty.setDirty(true);
        }
    }

    private void onSecurityAction() {
        if (webCBSecurity.getSelectedIndex() == 0) {
            if (JOptionPane.showConfirmDialog(this,
                    AppLocal.getIntString("message.cardnew"),
                    AppLocal.getIntString("title.editor"),
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION) {
                m_jcard.setText("C" + StringUtils.getCardNumber());
                m_Dirty.setDirty(true);
            }
        }

        if (webCBSecurity.getSelectedIndex() == 1) {
            if (JOptionPane.showConfirmDialog(this,
                    AppLocal.getIntString("message.cardremove"),
                    AppLocal.getIntString("title.editor"),
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION) {
                m_jcard.setText(null);
                m_Dirty.setDirty(true);
            }
        }

        if (webCBSecurity.getSelectedIndex() == 2) {
            JOptionPane.showConfirmDialog(this,
                    AppLocal.getIntString("message.ibuttonassign"),
                    AppLocal.getIntString("title.editor"),
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void onNameLabelClicked(MouseEvent evt) {
        if (evt.getClickCount() == 2 && m_oId != null) {
            StringSelection stringSelection = new StringSelection(m_oId);
            Clipboard clpbrd = Toolkit.getDefaultToolkit().getSystemClipboard();
            clpbrd.setContents(stringSelection, null);

            JOptionPane.showMessageDialog(this,
                    AppLocal.getIntString("message.uuidcopy"));
        }
    }
}
