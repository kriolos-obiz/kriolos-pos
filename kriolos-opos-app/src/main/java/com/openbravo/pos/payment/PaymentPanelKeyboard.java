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

import com.openbravo.basic.AppLocal;
import com.openbravo.editor.JEditorKeys;
import com.openbravo.editor.JEditorString;
import com.openbravo.editor.JEditorStringNumber;
import com.openbravo.util.LuhnAlgorithm;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import javax.swing.BoxLayout;
import javax.swing.GroupLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.LayoutStyle;

/**
 *
 * @author adrianromero
 */
public class PaymentPanelKeyboard extends javax.swing.JPanel implements PaymentPanel {

    private static final long serialVersionUID = 1L;
    
    private double m_dTotal;
    private String m_sTransactionID;
    private final JPaymentNotifier m_notifier;

    public PaymentPanelKeyboard(JPaymentNotifier notifier) {
        
        m_notifier = notifier;
        
        initComponents();  
        
        m_jHolderName.addPropertyChangeListener("Edition", new RecalculateName());
        m_jCardNumber.addPropertyChangeListener("Edition", new RecalculateName());
        m_jExpirationDate.addPropertyChangeListener("Edition", new RecalculateName());
        
        
        m_jHolderName.addEditorKeys(m_jKeys);
        m_jCardNumber.addEditorKeys(m_jKeys);
        m_jExpirationDate.addEditorKeys(m_jKeys);

    }
    
    @Override
    public JComponent getComponent() {
        return this;
    }
    
    @Override
    public void activate(String sTransaction, double dTotal) {
        
        m_sTransactionID = sTransaction;
        m_dTotal = dTotal;
        
        resetState();
        
        m_jHolderName.activate();
    }
    
    private void resetState() {
        
        m_notifier.setStatus(false, false);  
              
        m_jHolderName.setText(null);
        m_jCardNumber.setText(null);
        m_jExpirationDate.setText(null);
    }
    
    @Override
    public PaymentInfoMagcard getPaymentInfoMagcard() {
        
        if (m_dTotal > 0.0) {
            return new PaymentInfoMagcard(
                    m_jHolderName.getText(),
                    m_jCardNumber.getText(), 
                    m_jExpirationDate.getText(),
                    null,
                    null,                    
                    null,                    
                    null,
                    null,
                    m_sTransactionID,
                    m_dTotal);
        } else {
            return new PaymentInfoMagcardRefund(
                    m_jHolderName.getText(),
                    m_jCardNumber.getText(), 
                    m_jExpirationDate.getText(),
                    null,
                    null,                    
                    null,                    
                    null,
                    null,
                    m_sTransactionID,
                    m_dTotal);
        }
    }    
    
    private class RecalculateName implements PropertyChangeListener {

        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            boolean isvalid = isValidHolder() && isValidCardNumber() && isValidExpirationDate();
            m_notifier.setStatus(isvalid, isvalid);
        }
    }  
    
    private boolean isValidHolder() {
        return !(m_jHolderName.getText() == null || m_jHolderName.getText().equals(""));
    }

    private boolean isValidCardNumber() {
        return (LuhnAlgorithm.checkCC(m_jCardNumber.getText()) && m_jCardNumber.getText().length() > 13 && m_jCardNumber.getText().length() < 20);
    }

    private boolean isValidExpirationDate() {
        return !(m_jExpirationDate.getText() == null || m_jExpirationDate.getText().length() != 4);
    }

    private JLabel jLabel1;
    private JLabel jLabel2;
    private JLabel jLabel6;
    private JLabel jLabel7;
    private JLabel jLabel8;
    private JPanel jPanel1;
    private JPanel jPanel2;
    private JPanel jPanel4;
    private JPanel jPanel5;
    private JEditorStringNumber m_jCardNumber;
    private JEditorStringNumber m_jExpirationDate;
    private JEditorString m_jHolderName;
    private JEditorKeys m_jKeys;

    JEditorString getHolderNameEditor() {
        return m_jHolderName;
    }

    JEditorStringNumber getCardNumberEditor() {
        return m_jCardNumber;
    }

    JEditorStringNumber getExpirationDateEditor() {
        return m_jExpirationDate;
    }

    JEditorKeys getEditorKeys() {
        return m_jKeys;
    }

    private void initComponents() {
        jPanel2 = new JPanel();
        jPanel1 = new JPanel();
        m_jKeys = new JEditorKeys();
        jPanel4 = new JPanel();
        m_jCardNumber = new JEditorStringNumber();
        m_jExpirationDate = new JEditorStringNumber();
        m_jHolderName = new JEditorString();
        jLabel8 = new JLabel();
        jLabel6 = new JLabel();
        jLabel7 = new JLabel();
        jLabel2 = new JLabel();
        jPanel5 = new JPanel();
        jLabel1 = new JLabel();

        setName("kriolos:payment:panel-keyboard");
        setLayout(new BorderLayout());

        jPanel2.setLayout(new BorderLayout());

        jPanel1.setLayout(new BoxLayout(jPanel1, BoxLayout.Y_AXIS));
        m_jKeys.setName("kriolos:payment:panel-keyboard-keys");
        jPanel1.add(m_jKeys);

        jPanel2.add(jPanel1, BorderLayout.NORTH);

        add(jPanel2, BorderLayout.EAST);

        jPanel4.setPreferredSize(new Dimension(400, 105));

        m_jCardNumber.setName("kriolos:payment:panel-keyboard-card-number");
        m_jCardNumber.setFont(new Font("Arial", Font.PLAIN, 14));
        m_jCardNumber.setMinimumSize(new Dimension(100, 30));
        m_jCardNumber.setPreferredSize(new Dimension(150, 30));

        m_jExpirationDate.setName("kriolos:payment:panel-keyboard-expiration-date");
        m_jExpirationDate.setFont(new Font("Arial", Font.PLAIN, 14));
        m_jExpirationDate.setMinimumSize(new Dimension(100, 30));
        m_jExpirationDate.setPreferredSize(new Dimension(150, 30));

        m_jHolderName.setName("kriolos:payment:panel-keyboard-holder");
        m_jHolderName.setFont(new Font("Arial", Font.PLAIN, 14));
        m_jHolderName.setMinimumSize(new Dimension(100, 30));
        m_jHolderName.setPreferredSize(new Dimension(150, 30));

        jLabel8.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel8.setText(AppLocal.getIntString("label.cardholder"));
        jLabel8.setPreferredSize(new Dimension(150, 30));

        jLabel6.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel6.setText(AppLocal.getIntString("label.cardnumber"));
        jLabel6.setPreferredSize(new Dimension(150, 30));

        jLabel7.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel7.setText(AppLocal.getIntString("label.cardexpdate"));
        jLabel7.setPreferredSize(new Dimension(150, 30));

        jLabel2.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel2.setText("MMYY");
        jLabel2.setPreferredSize(new Dimension(150, 30));

        GroupLayout jPanel4Layout = new GroupLayout(jPanel4);
        jPanel4.setLayout(jPanel4Layout);
        jPanel4Layout.setHorizontalGroup(
                jPanel4Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(jPanel4Layout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(jPanel4Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                        .addGroup(jPanel4Layout.createSequentialGroup()
                                                .addComponent(jLabel7, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                                .addComponent(m_jExpirationDate, GroupLayout.PREFERRED_SIZE, 90, GroupLayout.PREFERRED_SIZE)
                                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                                .addComponent(jLabel2, GroupLayout.PREFERRED_SIZE, 61, GroupLayout.PREFERRED_SIZE))
                                        .addGroup(jPanel4Layout.createSequentialGroup()
                                                .addComponent(jLabel8, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                                .addComponent(m_jHolderName, GroupLayout.PREFERRED_SIZE, 200, GroupLayout.PREFERRED_SIZE))
                                        .addGroup(jPanel4Layout.createSequentialGroup()
                                                .addComponent(jLabel6, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                                .addComponent(m_jCardNumber, GroupLayout.PREFERRED_SIZE, 200, GroupLayout.PREFERRED_SIZE)))
                                .addContainerGap())
        );
        jPanel4Layout.setVerticalGroup(
                jPanel4Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(jPanel4Layout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(jPanel4Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                        .addComponent(jLabel8, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(m_jHolderName, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                .addGroup(jPanel4Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                        .addComponent(jLabel6, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(m_jCardNumber, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                .addGroup(jPanel4Layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                        .addComponent(m_jExpirationDate, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(jLabel7, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addComponent(jLabel2, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                .addContainerGap(177, Short.MAX_VALUE))
        );

        add(jPanel4, BorderLayout.CENTER);

        jPanel5.setPreferredSize(new Dimension(350, 45));

        jLabel1.setFont(jLabel1.getFont().deriveFont(jLabel1.getFont().getStyle() | Font.BOLD));
        jLabel1.setText(AppLocal.getIntString("message.paymentgatewaytype"));
        jPanel5.add(jLabel1);

        add(jPanel5, BorderLayout.NORTH);
    }
}
