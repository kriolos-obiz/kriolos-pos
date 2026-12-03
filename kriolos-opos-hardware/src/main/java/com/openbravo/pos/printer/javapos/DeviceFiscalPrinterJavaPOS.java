/*
 * Copyright (C) 2022 KriolOS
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
package com.openbravo.pos.printer.javapos;

import com.openbravo.pos.spi.hardware.printer.VirtualFiscalPrinter;
import com.openbravo.pos.spi.hardware.printer.TicketPrinterException;
import com.openbravo.util.RoundUtils;
import javax.swing.JComponent;
import jpos.FiscalPrinter;
import jpos.JposException;

/**
 *
 * @author JG uniCenta
 * @author KriolOS
 */
public class DeviceFiscalPrinterJavaPOS extends javax.swing.JPanel implements VirtualFiscalPrinter {

    private static final long serialVersionUID = 1L;

    private final String m_sName;
    
    private final FiscalPrinter m_fiscal;
    
    /** Creates new form DeviceFiscalPrinterJavaPOSPanel
     * @param sDeviceFiscalPrinterName
     * @throws com.openbravo.pos.spi.hardware.printer.TicketPrinterException */
    public DeviceFiscalPrinterJavaPOS(String sDeviceFiscalPrinterName) throws TicketPrinterException {
        m_sName = sDeviceFiscalPrinterName;
        
        
        m_fiscal = new FiscalPrinter();
        try {       
            m_fiscal.open(m_sName);
            m_fiscal.claim(10000);
            m_fiscal.setDeviceEnabled(true);
            // m_printer.setMapMode(POSPrinterConst.PTR_MM_METRIC);  // unit = 1/100 mm - i.e. 1 cm = 10 mm = 10 * 100 units

            m_fiscal.setCheckTotal(false);
            
        } catch (JposException e) {
            throw new TicketPrinterException(e.getMessage(), e);
        }
        
        initComponents();
        
        
    }
 
    /**
     *
     * @return
     */
    @Override
    public String getFiscalName() {
        return m_sName;
    }

    @Override
    public <T> T getComponent(Class<T> targetType) {
        if (targetType.isInstance(this)) {
            return targetType.cast(this);
        }
        return null;
    }

    /**
     * @deprecated Use {@link #getComponent(Class)} instead.
     */
    @Deprecated
    public JComponent getFiscalComponent() {
        return this;
    }

    
    /**
     *
     */
    @Override
    public void beginReceipt() {
        try {
            m_fiscal.beginFiscalReceipt(true);
        } catch (JposException e) {
            java.util.logging.Logger.getLogger(DeviceFiscalPrinterJavaPOS.class.getName()).log(java.util.logging.Level.FINE, "Hardware I/O exception ignored", e);
        }
    }

    /**
     *
     */
    @Override
    public void endReceipt() {
        try {
            m_fiscal.endFiscalReceipt(false);
        } catch (JposException e) {
            java.util.logging.Logger.getLogger(DeviceFiscalPrinterJavaPOS.class.getName()).log(java.util.logging.Level.FINE, "Hardware I/O exception ignored", e);
        }        
    }
    
    /**
     *
     * @param sproduct
     * @param dprice
     * @param dunits
     * @param taxinfo
     */
    @Override
    public void printLine(String sproduct, double dprice, double dunits, int taxinfo) {
        try {
            m_fiscal.printRecItem(sproduct, roundFiscal(dprice * dunits), (int)(dunits * 1000), taxinfo, roundFiscal(dprice), "");
        } catch (JposException e) {
            java.util.logging.Logger.getLogger(DeviceFiscalPrinterJavaPOS.class.getName()).log(java.util.logging.Level.FINE, "Hardware I/O exception ignored", e);
        }             
    }
    
    /**
     *
     * @param smessage
     */
    @Override
    public void printMessage(String smessage) {
        try {
            m_fiscal.printRecMessage(smessage);
        } catch (JposException e) {
            java.util.logging.Logger.getLogger(DeviceFiscalPrinterJavaPOS.class.getName()).log(java.util.logging.Level.FINE, "Hardware I/O exception ignored", e);
        } 
    }
    
    /**
     *
     * @param sPayment
     * @param dpaid
     */
    @Override
    public void printTotal(String sPayment, double dpaid) {
        try {
            // el primer valor es el total calculado por la aplicacion.
            // al poner 0 no se debe chequear: CAPCHECKTOTAL = false.
            m_fiscal.printRecTotal(0, roundFiscal(dpaid), sPayment);
        } catch (JposException e) {
            java.util.logging.Logger.getLogger(DeviceFiscalPrinterJavaPOS.class.getName()).log(java.util.logging.Level.FINE, "Hardware I/O exception ignored", e);
        }          
    }
    
    /**
     *
     */
    @Override
    public void printZReport() {
        try {
            m_fiscal.printZReport();
        } catch (JposException e) {
            java.util.logging.Logger.getLogger(DeviceFiscalPrinterJavaPOS.class.getName()).log(java.util.logging.Level.FINE, "Hardware I/O exception ignored", e);
        }          
    }
    
    /**
     *
     */
    @Override
    public void printXReport() {
        try {
            m_fiscal.printXReport();
        } catch (JposException e) {
            java.util.logging.Logger.getLogger(DeviceFiscalPrinterJavaPOS.class.getName()).log(java.util.logging.Level.FINE, "Hardware I/O exception ignored", e);
        }     
    }
    
    @Override
    @SuppressWarnings("deprecation")
    protected void finalize() throws Throwable {
    
        m_fiscal.setDeviceEnabled(false);
        m_fiscal.release();
        m_fiscal.close();    
    } 
    
    private int roundFiscal(double value) {
        return (int) Math.floor(RoundUtils.round(value) * 10000.0 + 0.5);
    }
    
    /** This method is called from within the constructor to
     * initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is
     * always regenerated by the Form Editor.
     */
    private void initComponents() {

        jButton1 = new javax.swing.JButton();
        jPanel1 = new javax.swing.JPanel();
        jTextField1 = new javax.swing.JTextField();
        jCheckBox1 = new javax.swing.JCheckBox();
        jTextField2 = new javax.swing.JTextField();
        jCheckBox2 = new javax.swing.JCheckBox();
        jTextField3 = new javax.swing.JTextField();
        jTextField4 = new javax.swing.JTextField();
        jTextField5 = new javax.swing.JTextField();
        jCheckBox3 = new javax.swing.JCheckBox();
        jCheckBox4 = new javax.swing.JCheckBox();
        jCheckBox5 = new javax.swing.JCheckBox();
        jButton2 = new javax.swing.JButton();

        setName("kriolos:hardware:device-fiscal-printer-javapos");
        setLayout(null);

        jButton1.setName("kriolos:hardware:device-fiscal-printer-javapos:btn-x-report");
        jButton1.setFont(new java.awt.Font("Arial", 0, 12));
        jButton1.setText("*X Report");
        jButton1.addActionListener(evt -> printXReport());
        add(jButton1);
        jButton1.setBounds(30, 10, 130, 23);

        jPanel1.setName("kriolos:hardware:device-fiscal-printer-javapos:receipt-panel");
        jPanel1.setBorder(javax.swing.BorderFactory.createTitledBorder("*Receipt Title"));
        jPanel1.setFont(new java.awt.Font("Arial", 0, 12));
        jPanel1.setLayout(null);

        jTextField1.setFont(new java.awt.Font("Arial", 0, 12));
        jTextField1.setText("jTextField1");
        jPanel1.add(jTextField1);
        jTextField1.setBounds(20, 30, 260, 25);

        jCheckBox1.setFont(new java.awt.Font("Arial", 0, 12));
        jCheckBox1.setText("jCheckBox1");
        jCheckBox1.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 0, 0));
        jCheckBox1.setMargin(new java.awt.Insets(0, 0, 0, 0));
        jPanel1.add(jCheckBox1);
        jCheckBox1.setBounds(290, 30, 110, 25);

        jTextField2.setFont(new java.awt.Font("Arial", 0, 12));
        jTextField2.setText("jTextField2");
        jPanel1.add(jTextField2);
        jTextField2.setBounds(20, 60, 260, 25);

        jCheckBox2.setFont(new java.awt.Font("Arial", 0, 12));
        jCheckBox2.setText("jCheckBox2");
        jCheckBox2.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 0, 0));
        jCheckBox2.setMargin(new java.awt.Insets(0, 0, 0, 0));
        jPanel1.add(jCheckBox2);
        jCheckBox2.setBounds(290, 60, 110, 25);

        jTextField3.setFont(new java.awt.Font("Arial", 0, 12));
        jTextField3.setText("jTextField3");
        jPanel1.add(jTextField3);
        jTextField3.setBounds(20, 90, 260, 25);

        jTextField4.setFont(new java.awt.Font("Arial", 0, 12));
        jTextField4.setText("jTextField4");
        jPanel1.add(jTextField4);
        jTextField4.setBounds(20, 120, 260, 25);

        jTextField5.setFont(new java.awt.Font("Arial", 0, 12));
        jTextField5.setText("jTextField5");
        jPanel1.add(jTextField5);
        jTextField5.setBounds(20, 150, 260, 25);

        jCheckBox3.setFont(new java.awt.Font("Arial", 0, 12));
        jCheckBox3.setText("jCheckBox3");
        jCheckBox3.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 0, 0));
        jCheckBox3.setMargin(new java.awt.Insets(0, 0, 0, 0));
        jPanel1.add(jCheckBox3);
        jCheckBox3.setBounds(290, 90, 110, 25);

        jCheckBox4.setFont(new java.awt.Font("Arial", 0, 12));
        jCheckBox4.setText("jCheckBox4");
        jCheckBox4.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 0, 0));
        jCheckBox4.setMargin(new java.awt.Insets(0, 0, 0, 0));
        jPanel1.add(jCheckBox4);
        jCheckBox4.setBounds(290, 120, 110, 25);

        jCheckBox5.setFont(new java.awt.Font("Arial", 0, 12));
        jCheckBox5.setText("jCheckBox5");
        jCheckBox5.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 0, 0));
        jCheckBox5.setMargin(new java.awt.Insets(0, 0, 0, 0));
        jPanel1.add(jCheckBox5);
        jCheckBox5.setBounds(290, 150, 110, 25);

        jButton2.setName("kriolos:hardware:device-fiscal-printer-javapos:btn-z-report");
        jButton2.setFont(new java.awt.Font("Arial", 0, 12));
        jButton2.setText("*Z Report");
        jButton2.addActionListener(evt -> printZReport());
        jPanel1.add(jButton2);
        jButton2.setBounds(20, 220, 130, 23);

        add(jPanel1);
        jPanel1.setBounds(10, 60, 470, 260);
    }

    private javax.swing.JButton jButton1;
    private javax.swing.JButton jButton2;
    private javax.swing.JCheckBox jCheckBox1;
    private javax.swing.JCheckBox jCheckBox2;
    private javax.swing.JCheckBox jCheckBox3;
    private javax.swing.JCheckBox jCheckBox4;
    private javax.swing.JCheckBox jCheckBox5;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JTextField jTextField1;
    private javax.swing.JTextField jTextField2;
    private javax.swing.JTextField jTextField3;
    private javax.swing.JTextField jTextField4;
    private javax.swing.JTextField jTextField5;

}
