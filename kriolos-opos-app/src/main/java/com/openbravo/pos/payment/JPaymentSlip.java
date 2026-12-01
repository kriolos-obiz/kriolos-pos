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
import com.openbravo.format.Formats;
import com.openbravo.pos.customers.CustomerInfoExt;
import com.openbravo.basic.AppLocal;
import com.openbravo.editor.JEditorCurrencyPositive;
import com.openbravo.editor.JEditorKeys;
import com.openbravo.util.RoundUtils;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.UIManager;

/**
 *
 * @author JG uniCenta
 */
public class JPaymentSlip extends javax.swing.JPanel implements JPaymentInterface {

    private static final long serialVersionUID = 1L;
    
    private final JPaymentNotifier paymentNotifier;

    private double totalPayed;
    private double totalToPay;
    

    public JPaymentSlip(JPaymentNotifier notifier) {
        
        paymentNotifier = notifier;
        
        initComponents();  
        
        m_jTendered.addPropertyChangeListener("Edition", new RecalculateState());
        m_jTendered.addEditorKeys(m_jKeys);
               
    }
    
    /**
     *
     * @param customerext
     * @param dTotal
     * @param transID
     */
    @Override
    public void activate(CustomerInfoExt customerext, double totalToPay, String transID) {
        
        this.totalToPay = totalToPay;     
        m_jTendered.reset();
        m_jTendered.activate();
        
        printState();
        
    }

    /**
     *
     * @return
     */
    @Override
    public PaymentInfo executePayment() {
        return new PaymentInfoTicket(totalPayed, "slip");      
    }

    /**
     *
     * @return
     */
    @Override
    public Component getComponent() {
        return this;
    }

    private void printState() {
        
        Double tenderedValue = m_jTendered.getValue();
        if (tenderedValue == null) {
            totalPayed = totalToPay;
        } else {
            totalPayed = tenderedValue;
        } 

        m_jMoneyEuros.setText(Formats.CURRENCY.formatValue(totalPayed));
        
        int iCompare = RoundUtils.compare(totalPayed, totalToPay);
        
        paymentNotifier.setStatus(totalPayed > 0.0 && iCompare <= 0, iCompare == 0);
    }
    
    private class RecalculateState implements PropertyChangeListener {
        @Override
        public void propertyChange(PropertyChangeEvent evt) {
            printState();
        }
    }     
    
    private JLabel jLabel8;
    private JPanel jPanel1;
    private JPanel jPanel2;
    private JPanel jPanel3;
    private JPanel jPanel4;
    private JEditorKeys m_jKeys;
    private JLabel m_jMoneyEuros;
    private JEditorCurrencyPositive m_jTendered;

    JLabel getAmountLabel() {
        return m_jMoneyEuros;
    }

    JEditorCurrencyPositive getTenderedEditor() {
        return m_jTendered;
    }

    JEditorKeys getEditorKeys() {
        return m_jKeys;
    }

    private void initComponents() {
        jPanel2 = new JPanel();
        jPanel1 = new JPanel();
        m_jKeys = new JEditorKeys();
        jPanel3 = new JPanel();
        m_jTendered = new JEditorCurrencyPositive();
        jPanel4 = new JPanel();
        jLabel8 = new JLabel();
        m_jMoneyEuros = new JLabel();

        setName("kriolos:payment:slip-panel");
        setLayout(new BorderLayout());

        jPanel2.setLayout(new BorderLayout());

        jPanel1.setLayout(new BoxLayout(jPanel1, BoxLayout.Y_AXIS));
        m_jKeys.setName("kriolos:payment:slip-keys");
        jPanel1.add(m_jKeys);

        jPanel3.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        jPanel3.setLayout(new BorderLayout());

        m_jTendered.setName("kriolos:payment:slip-tendered-input");
        m_jTendered.setFont(new Font("Tahoma", Font.PLAIN, 12));
        jPanel3.add(m_jTendered, BorderLayout.CENTER);

        jPanel1.add(jPanel3);

        jPanel2.add(jPanel1, BorderLayout.NORTH);

        add(jPanel2, BorderLayout.EAST);

        jPanel4.setFont(new Font("Arial", Font.PLAIN, 12));
        jPanel4.setLayout(null);

        jLabel8.setFont(jLabel8.getFont());
        jLabel8.setText(AppLocal.getIntString("label.InputCash"));
        jLabel8.setPreferredSize(new Dimension(100, 30));
        jPanel4.add(jLabel8);
        jLabel8.setBounds(10, 4, 100, 30);

        m_jMoneyEuros.setName("kriolos:payment:slip-amount");
        m_jMoneyEuros.setBackground(new Color(248, 248, 248));
        m_jMoneyEuros.setFont(new Font("Arial", Font.BOLD, 18));
        m_jMoneyEuros.setHorizontalAlignment(SwingConstants.RIGHT);
        m_jMoneyEuros.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UIManager.getDefaults().getColor("Button.darkShadow")),
                BorderFactory.createEmptyBorder(1, 4, 1, 4)));
        m_jMoneyEuros.setOpaque(true);
        m_jMoneyEuros.setPreferredSize(new Dimension(180, 30));
        jPanel4.add(m_jMoneyEuros);
        m_jMoneyEuros.setBounds(120, 4, 180, 30);

        add(jPanel4, BorderLayout.CENTER);
    }

}
