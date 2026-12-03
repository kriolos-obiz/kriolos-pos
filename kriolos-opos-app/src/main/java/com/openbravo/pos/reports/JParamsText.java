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

package com.openbravo.pos.reports;

import com.openbravo.basic.BasicException;
import com.openbravo.data.loader.Datas;
import com.openbravo.data.loader.QBFCompareEnum;
import com.openbravo.data.loader.SerializerWrite;
import com.openbravo.data.loader.SerializerWriteBasic;
import com.openbravo.format.Formats;
import com.openbravo.basic.AppLocal;
import com.openbravo.pos.panels.AppView;
import java.awt.Component;

/**
 *
 * @author  adrianromero
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public final class JParamsText extends javax.swing.JPanel implements ReportEditorCreator {
    private static final long serialVersionUID = 1L;
    
    private Datas datasvalue;
    private Formats formatsvalue;
    private QBFCompareEnum comparevalue;
    
    /** Creates new form JParamsText */
    public JParamsText() {
        initComponents();
        
        setLabel(AppLocal.getIntString("label.value"));
        setType(Formats.STRING);
    }
    
    /**
     *
     * @param label
     */
    public JParamsText(String label) {
        
        initComponents();
        
        setLabel(label);    
        setType(Formats.STRING);
    }
    
    /**
     *
     * @param label
     * @param format
     */
    public JParamsText(String label, Formats format) {
        
        initComponents();
        
        setLabel(label);    
        setType(format);
    }
    
    /**
     *
     * @param label
     * @param format
     * @param data
     */
    public JParamsText(String label, Formats format, Datas data) {
        
        initComponents();
        
        setLabel(label);    
        setType(format, data);
    }
    
    /**
     *
     * @param label
     */
    public void setLabel(String label) {
        lblField.setText(label);
    }
    
    /**
     *
     * @param format
     * @param data
     */
    public void setType(Formats format, Datas data) {
        formatsvalue = format;
        datasvalue = data;
        setDefaultCompare();
    }
    
    /**
     *
     * @param format
     */
    public void setType(Formats format) {
        
        if (Formats.INT == format) {
             setType(format, Datas.INT);
        } else if (Formats.DOUBLE == format || Formats.CURRENCY == format || Formats.PERCENT == format) {
             setType(format, Datas.DOUBLE);
        } else if (Formats.DATE == format || Formats.TIME == format || Formats.TIMESTAMP == format) {
             setType(format, Datas.TIMESTAMP);
        } else if (Formats.BOOLEAN == format) {
             setType(format, Datas.BOOLEAN);
        } else { // if (Formats.STRING == format) {
            setType(format, Datas.STRING);
        }
    }
    
    /**
     *
     * @param compare
     */
    public void setCompare(QBFCompareEnum compare) {
        comparevalue = compare;
    }
    
    private void setDefaultCompare() {
        if (Formats.INT == formatsvalue) {
             comparevalue = QBFCompareEnum.COMP_LESSOREQUALS;
        } else if (Formats.DOUBLE == formatsvalue || Formats.CURRENCY == formatsvalue || Formats.PERCENT == formatsvalue) {
             comparevalue = QBFCompareEnum.COMP_LESSOREQUALS;
        } else if (Formats.DATE == formatsvalue || Formats.TIME == formatsvalue || Formats.TIMESTAMP == formatsvalue) {
             comparevalue = QBFCompareEnum.COMP_GREATEROREQUALS;
        } else if (Formats.BOOLEAN == formatsvalue) {
             comparevalue = QBFCompareEnum.COMP_EQUALS;
        } else { // if (Formats.STRING == formatsvalue) {
             comparevalue = QBFCompareEnum.COMP_RE;
        }
    }
    
    /**
     *
     * @param app
     */
    @Override
    public void init(AppView app) {
    }

    /**
     *
     * @throws BasicException
     */
    @Override
    public void activate() throws BasicException {
        txtField.setText(null);
    }
    
    /**
     *
     * @return
     */
    @Override
    public SerializerWrite<?> getSerializerWrite() {
        return new SerializerWriteBasic(new Datas<?>[] {Datas.OBJECT, datasvalue});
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
     * @return
     * @throws BasicException
     */
    @Override
    public Object createValue() throws BasicException {
        
        Object value = formatsvalue.parseValue(txtField.getText());
        txtField.setText(formatsvalue.formatValue(value));
        
        if (value == null) {        
            return new Object[] {QBFCompareEnum.COMP_NONE, null};
        } else {
            return new Object[] {comparevalue, value};
        }
    }      
    
    /** This method is called from within the constructor to
     * initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is
     * always regenerated by the Form Editor.
     */
    private void initComponents() {

        lblField = new javax.swing.JLabel();
        txtField = new javax.swing.JTextField();

        setName("kriolos:reports:params-text");
        setMaximumSize(new java.awt.Dimension(265, 42));
        setMinimumSize(new java.awt.Dimension(265, 42));
        setPreferredSize(new java.awt.Dimension(265, 42));

        lblField.setName("kriolos:reports:params-text:label");
        lblField.setFont(new java.awt.Font("Arial", 0, 14));
        lblField.setText("***");
        lblField.setPreferredSize(new java.awt.Dimension(0, 30));

        txtField.setName("kriolos:reports:params-text:field");
        txtField.setFont(new java.awt.Font("Arial", 0, 14));
        txtField.setMaximumSize(new java.awt.Dimension(150, 30));
        txtField.setMinimumSize(new java.awt.Dimension(150, 30));
        txtField.setPreferredSize(new java.awt.Dimension(150, 30));

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblField, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(4, 4, 4)
                .addComponent(txtField, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txtField, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblField, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
    }

    javax.swing.JLabel getFieldLabel() {
        return lblField;
    }

    javax.swing.JTextField getTextField() {
        return txtField;
    }

    private javax.swing.JLabel lblField;
    private javax.swing.JTextField txtField;

}
