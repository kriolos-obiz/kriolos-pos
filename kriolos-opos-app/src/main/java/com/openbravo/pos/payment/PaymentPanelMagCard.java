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

package com.openbravo.pos.payment;

import com.openbravo.data.gui.JMessagePanel;
import com.openbravo.data.gui.MessageInf;
import com.openbravo.pos.config.AppConfig;
import com.openbravo.basic.AppLocal;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.*;

import jpos.JposException;
import jpos.MSR;
import jpos.MSRControl113;
import jpos.events.DataEvent;
import jpos.events.DataListener;
import jpos.events.ErrorEvent;
import jpos.events.ErrorListener;

public class PaymentPanelMagCard extends javax.swing.JPanel implements PaymentPanel,
        DataListener, ErrorListener {

    private static final long serialVersionUID = 1L;
    
    private JPaymentNotifier m_notifier;
    private MagCardReader m_cardreader;
    private String track1 = null;
    private String track2 = null;
    private String track3 = null;
    private String m_sTransactionID;
    private double m_dTotal;
    // --------------------MagTeck variables----------------------------//
    String track1DataTextField = null;
    String track2DataTextField = null;
    String track3DataTextField = null;
    String additionalSecurityInformationTextField = null;
    String track1DataEncryptedTextField = null;
    String track2DataEncryptedTextField = null;
    String track3DataEncryptedTextField = null;
    //JButton clearButton = new JButton("Clear");
    String infoLine = "";
    String title = "";
    String resultValue = "";
    boolean enabled = false;
    boolean openDevice = false;
    boolean init = true;
    String logicalDeviceName = "MagTekMSR_Encrypted";
    String encryptedCardData = null;
    String encryptionKey = null;
    MSRControl113 msr = null;
    //----------------------------------------------------------------------//
    
    /**
     * Creates new form JMagCardReader
     */
    // public PaymentPanelMagCard(String sReader, JPaymentNotifier notifier) {
    public PaymentPanelMagCard(MagCardReader cardreader, JPaymentNotifier notifier) {
        m_notifier = notifier;
        m_cardreader = cardreader;

        initComponents();
        

        AppConfig config = AppConfig.getInstance();
        config.load();


        if (m_cardreader != null) {
            // They will be able to pay by card
            m_jKeyFactory.addKeyListener(new KeyBarsListener());   
            jReset.setEnabled(true);
        } else {
            jReset.setEnabled(false);
        }
        //---------------------------------------------------//

        msr = new MSR();
        msr.addDataListener(this);
        msr.addErrorListener(this);
    }
    
    private void processMSRSession() {


        if ((this.logicalDeviceName != null) && (!"".equals(this.logicalDeviceName))) {
            if (this.openDevice) {
                try {
                    msr.close();
                } catch (JposException localJposException1) {
                    JMessagePanel.showMessage(this, new MessageInf(MessageInf.SGN_WARNING, "Error Occurred: " + localJposException1.getMessage()));
                }
            }
            try {
                msr.open(this.logicalDeviceName);
                this.openDevice = true;
            } catch (JposException localJposException2) {
                JMessagePanel.showMessage(this, new MessageInf(MessageInf.SGN_WARNING, "Error Occurred: " + localJposException2.getMessage()));
            }
            //Clear the field data.
            clear();

            try {
                this.msr.claim(1000);
            } catch (JposException localJposException3) {
                JMessagePanel.showMessage(this, new MessageInf(MessageInf.SGN_WARNING, "Error Occurred: " + localJposException3.getMessage()));
            }
            try {
                this.msr.setDataEventEnabled(true);
            } catch (JposException localJposException5) {
                JMessagePanel.showMessage(this, new MessageInf(MessageInf.SGN_WARNING, "Error Occurred: " + localJposException5.getMessage()));
            }
            try {
                this.msr.setDeviceEnabled(true);
                this.enabled = true;
            } catch (JposException localJposException4) {
                this.enabled = false;
                JMessagePanel.showMessage(this, new MessageInf(MessageInf.SGN_WARNING, "Error Occurred: " + localJposException4.getMessage()));
            }
        }
    }

    public void clear() {
        this.track1DataTextField = "";
        this.track2DataTextField = "";
        this.track3DataTextField = "";
        this.additionalSecurityInformationTextField = "";
        this.track1DataEncryptedTextField = "";
        this.track2DataEncryptedTextField = "";
        this.track3DataEncryptedTextField = "";
    }

    @Override
    public void dataOccurred(DataEvent paramDataEvent) {
        String str = "";
        byte[] arrayOfByte = new byte[0];
        try {
            arrayOfByte = this.msr.getTrack1Data();
            str = new String(arrayOfByte);
            if (str.length() == 0) {
                str = "";
            }
            this.track1DataTextField = str;

            arrayOfByte = this.msr.getTrack2Data();
            str = new String(arrayOfByte);
            if (str.length() == 0) {
                str = "";
            }
            this.track2DataTextField = str;

            arrayOfByte = this.msr.getTrack3Data();
            str = new String(arrayOfByte);
            if (str.length() == 0) {
                str = "";
            }
            this.track3DataTextField = str;

            arrayOfByte = this.msr.getAdditionalSecurityInformation();
            str = new String(arrayOfByte);
            if (str.length() == 0) {
                str = "";
            }
            this.additionalSecurityInformationTextField = str;

            arrayOfByte = this.msr.getTrack1EncryptedData();
            str = new String(arrayOfByte);
            if (str.length() == 0) {
                str = "";
            }
            this.track1DataEncryptedTextField = str;

            arrayOfByte = this.msr.getTrack2EncryptedData();
            str = new String(arrayOfByte);
            if (str.length() == 0) {
                str = "";
            }
            this.track2DataEncryptedTextField = str;

            arrayOfByte = this.msr.getTrack3EncryptedData();
            str = new String(arrayOfByte);
            if (str.length() == 0) {
                str = "";
            }
            this.track3DataEncryptedTextField = str;
            this.msr.setDataEventEnabled(true);

            encryptedCardData = track2DataEncryptedTextField;
            encryptionKey = additionalSecurityInformationTextField;

            char[] cData = ("%" + track1DataTextField + "?;" + track2DataTextField + "?").toCharArray();

            if (cData.length > 0) {
                for (int i = 0; i < cData.length; i++) {
                    stateTransition(cData[i]);
                }
            }
        } catch (JposException localJposException) {
            processJposException(localJposException, "");
        }
    }

    @Override
    public void errorOccurred(ErrorEvent paramErrorEvent) {
        String str1 = Integer.toString(paramErrorEvent.getErrorCode());
        String str2 = Integer.toString(paramErrorEvent.getErrorCodeExtended());
        String str3 = Integer.toString(paramErrorEvent.getErrorLocus());
        String str4 = Integer.toString(paramErrorEvent.getErrorResponse());

        JMessagePanel.showMessage(this, new MessageInf(MessageInf.SGN_DANGER,
                "ErrorEvent: EC=" + str1 + ", ECE=" + str2 + ", EL=" + str3 + ", ER=" + str4));
    }

    private void processJposException(JposException paramJposException, String paramString) {
        JMessagePanel.showMessage(this, new MessageInf(MessageInf.SGN_DANGER,
                "Exception: " + paramJposException.getMessage() + " with errorCode = "
                + paramJposException.getErrorCode() + ", errorCodeExtended = "
                + paramJposException.getErrorCodeExtended()));
    }
    //--------------------------------------------------------------//

    @Override
    public JComponent getComponent() {
        return this;
    }
    
    @Override
    public void activate(String sTransaction, double dTotal) {
        m_sTransactionID = sTransaction;
        m_dTotal = dTotal;
        resetState();
        m_jKeyFactory.setText(null);       
        java.awt.EventQueue.invokeLater(new Runnable() {
            @Override
            public void run() {
                m_jKeyFactory.requestFocus();
            }
        });
    }
    
    private void resetState() {
        
        m_notifier.setStatus(false, false);  
              
        m_jHolderName.setText(null);
        m_jCardNumber.setText(null);
        m_jExpirationDate.setText(null);
        track1 = null;
        track2 = null;
        track3 = null;
        
        if (m_cardreader != null) {
            // Se van a poder efectuar pagos con tarjeta
            m_cardreader.reset();
        }
        //clear();
    }
    
    @Override
    public PaymentInfoMagcard getPaymentInfoMagcard() {

        if (m_dTotal > 0.0) {
            return new PaymentInfoMagcard(
                    m_jHolderName.getText(),
                    m_jCardNumber.getText(), 
                    m_jExpirationDate.getText(),
                    track1,
                    track2,
                    track3,
                    encryptedCardData,
                    encryptionKey,
                    m_sTransactionID,
                    m_dTotal);
        } else {
            return new PaymentInfoMagcardRefund(
                    m_jHolderName.getText(),
                    m_jCardNumber.getText(), 
                    m_jExpirationDate.getText(),
                    track1,
                    track2,
                    track3,
                    encryptedCardData,
                    encryptionKey,
                    m_sTransactionID,
                    m_dTotal);
        }
    } 
    
    private void stateTransition(char cTrans) {
        
        m_cardreader.appendChar(cTrans);
        
        if (m_cardreader.isComplete()) {
            m_jHolderName.setText(m_cardreader.getHolderName());
            m_jCardNumber.setText(m_cardreader.getCardNumber());
            m_jExpirationDate.setText(m_cardreader.getExpirationDate()); 
            track1 = m_cardreader.getTrack1();
            track2 = m_cardreader.getTrack2();
            track3 = m_cardreader.getTrack3();
            m_notifier.setStatus(true, true);  

            m_jKeyFactory.addKeyListener(new KeyBarsListener());
            jReset.setEnabled(true);

        } else {
            m_jHolderName.setText(null);
            m_jCardNumber.setText(null);
            m_jExpirationDate.setText(null); 
            track1 = null;
            track3 = null;
            track3 = null;
            m_notifier.setStatus(false, false);  
        }      
    }    
    
    private class KeyBarsListener extends java.awt.event.KeyAdapter {
        
        @Override
        public void keyTyped(java.awt.event.KeyEvent e) {
            m_jKeyFactory.setText(null);
            stateTransition(e.getKeyChar());
        }
    }   
    
    private JLabel jLabel1;
    private JLabel jLabel6;
    private JLabel jLabel7;
    private JLabel jLabel8;
    private JPanel jPanel1;
    private JPanel jPanel2;
    private JButton jReset;
    private JLabel m_jCardNumber;
    private JLabel m_jExpirationDate;
    private JLabel m_jHolderName;
    private JTextArea m_jKeyFactory;

    JLabel getHolderNameLabel() {
        return m_jHolderName;
    }

    JLabel getCardNumberLabel() {
        return m_jCardNumber;
    }

    JLabel getExpirationDateLabel() {
        return m_jExpirationDate;
    }

    JButton getResetButton() {
        return jReset;
    }

    JTextArea getKeyFactoryArea() {
        return m_jKeyFactory;
    }

    private void initComponents() {
        jPanel2 = new JPanel();
        jLabel1 = new JLabel();
        jPanel1 = new JPanel();
        jReset = new JButton();
        m_jKeyFactory = new JTextArea();
        jLabel6 = new JLabel();
        jLabel7 = new JLabel();
        m_jExpirationDate = new JLabel();
        m_jCardNumber = new JLabel();
        jLabel8 = new JLabel();
        m_jHolderName = new JLabel();

        setName("kriolos:payment:panel-magcard");
        setLayout(new BorderLayout());

        jLabel1.setFont(jLabel1.getFont().deriveFont(jLabel1.getFont().getStyle() | Font.BOLD));
        jLabel1.setHorizontalAlignment(SwingConstants.CENTER);
        jLabel1.setText(AppLocal.getIntString("message.paymentgatewayswipe"));
        jLabel1.setMaximumSize(new Dimension(300, 22));
        jLabel1.setMinimumSize(new Dimension(300, 22));
        jLabel1.setPreferredSize(new Dimension(300, 25));
        jPanel2.add(jLabel1);

        add(jPanel2, BorderLayout.NORTH);

        jReset.setName("kriolos:payment:panel-magcard-reset");
        jReset.setFont(new Font("Arial", Font.PLAIN, 11));
        jReset.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/reload.png")));
        jReset.setText(AppLocal.getIntString("button.reset"));
        jReset.setFocusPainted(false);
        jReset.setFocusable(false);
        jReset.setPreferredSize(new Dimension(100, 45));
        jReset.setRequestFocusEnabled(false);
        jReset.addActionListener(evt -> resetState());

        m_jKeyFactory.setName("kriolos:payment:panel-magcard-key-factory");
        m_jKeyFactory.setPreferredSize(new Dimension(1, 1));

        jLabel6.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel6.setText(AppLocal.getIntString("label.cardnumber"));
        jLabel6.setPreferredSize(new Dimension(150, 30));

        jLabel7.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel7.setText(AppLocal.getIntString("label.cardexpdate"));
        jLabel7.setPreferredSize(new Dimension(150, 30));

        m_jExpirationDate.setName("kriolos:payment:panel-magcard-expiration-date");
        m_jExpirationDate.setFont(new Font("Arial", Font.PLAIN, 14));
        m_jExpirationDate.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UIManager.getDefaults().getColor("Button.darkShadow")),
                BorderFactory.createEmptyBorder(1, 4, 1, 4)));
        m_jExpirationDate.setOpaque(true);
        m_jExpirationDate.setPreferredSize(new Dimension(180, 30));

        m_jCardNumber.setName("kriolos:payment:panel-magcard-card-number");
        m_jCardNumber.setFont(new Font("Arial", Font.PLAIN, 14));
        m_jCardNumber.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UIManager.getDefaults().getColor("Button.darkShadow")),
                BorderFactory.createEmptyBorder(1, 4, 1, 4)));
        m_jCardNumber.setOpaque(true);
        m_jCardNumber.setPreferredSize(new Dimension(200, 30));

        jLabel8.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel8.setText(AppLocal.getIntString("label.cardholder"));
        jLabel8.setPreferredSize(new Dimension(150, 30));

        m_jHolderName.setName("kriolos:payment:panel-magcard-holder");
        m_jHolderName.setBackground(Color.white);
        m_jHolderName.setFont(new Font("Arial", Font.PLAIN, 14));
        m_jHolderName.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UIManager.getDefaults().getColor("Button.darkShadow")),
                BorderFactory.createEmptyBorder(1, 4, 1, 4)));
        m_jHolderName.setOpaque(true);
        m_jHolderName.setPreferredSize(new Dimension(200, 30));

        GroupLayout jPanel1Layout = new GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
                jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(jPanel1Layout.createSequentialGroup()
                                .addComponent(m_jKeyFactory, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                        .addComponent(jLabel6, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(jLabel7, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(jLabel8, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                        .addComponent(m_jExpirationDate, GroupLayout.PREFERRED_SIZE, 70, GroupLayout.PREFERRED_SIZE)
                                        .addGroup(jPanel1Layout.createSequentialGroup()
                                                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.TRAILING)
                                                        .addComponent(m_jHolderName, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                        .addComponent(m_jCardNumber, GroupLayout.Alignment.LEADING, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                                .addGap(18, 18, 18)
                                                .addComponent(jReset, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)))
                                .addGap(22, 22, 22))
        );
        jPanel1Layout.setVerticalGroup(
                jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(jPanel1Layout.createSequentialGroup()
                                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                        .addComponent(m_jKeyFactory, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addGroup(jPanel1Layout.createSequentialGroup()
                                                .addContainerGap()
                                                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                                        .addComponent(jReset, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                        .addGroup(jPanel1Layout.createSequentialGroup()
                                                                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                                                        .addComponent(jLabel8, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                                        .addComponent(m_jHolderName, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                                                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                                                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                                                        .addComponent(jLabel6, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                                        .addComponent(m_jCardNumber, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))))
                                                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                                .addGroup(jPanel1Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                                        .addComponent(m_jExpirationDate, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                        .addComponent(jLabel7, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))))
                                .addGap(17, 17, 17))
        );

        add(jPanel1, BorderLayout.CENTER);
    }
}
