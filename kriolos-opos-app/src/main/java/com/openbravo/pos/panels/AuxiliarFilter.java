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

package com.openbravo.pos.panels;

import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.MessageInf;
import com.openbravo.data.loader.SerializerWrite;
import com.openbravo.data.loader.SerializerWriteString;
import com.openbravo.pos.catalog.CatalogService;
import com.openbravo.basic.AppLocal;
import com.openbravo.pos.pim.DataLogicPIM;
import com.openbravo.pos.reports.ReportEditorCreator;
import com.openbravo.pos.ticket.ProductInfoExt;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.EventListener;
import javax.swing.GroupLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextField;
import javax.swing.LayoutStyle;
import javax.swing.event.EventListenerList;

/**
 *
 * @author jaroslawwozniak
 * @author adrianromero
 */
@SuppressWarnings("removal")
public class AuxiliarFilter extends javax.swing.JPanel implements ReportEditorCreator {
    private static final long serialVersionUID = 1L;

    private ProductInfoExt product;
    private CatalogService catalogService;
    private DataLogicPIM dataLogicPIM;
    private AppView appView;
    
    /**
     *
     */
    protected EventListenerList listeners = new EventListenerList();

    /** Creates new form AuxiliarFilter */
    public AuxiliarFilter() {
        initComponents();
    }

    /**
     *
     * @param app
     */
    @Override
    public void init(AppView app) {   
        this.appView = app;
        this.catalogService = app.getBean(CatalogService.class);
        this.dataLogicPIM = (catalogService instanceof DataLogicPIM) ? (DataLogicPIM) catalogService : null;
    }

    /**
     *
     * @throws BasicException
     */
    @Override
    public void activate() throws BasicException {
        product = null;
        m_jSearch.setText(null);
        m_jBarcode1.setText(null);
        m_jReference1.setText(null);        
    }

    /**
     *
     * @return
     */
    @Override
    public SerializerWrite<?> getSerializerWrite() {
        return SerializerWriteString.INSTANCE;
    }

    /**
     *
     * @param l
     */
    public void addActionListener(ActionListener l){
        listeners.add(ActionListener.class, l);
    }
    
    /**
     *
     * @param l
     */
    public void removeActionListener(ActionListener l) {
        listeners.remove(ActionListener.class, l);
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
        return product == null ? null : product.getID();
    }
    
    /**
     *
     * @return
     */
    public ProductInfoExt getProductInfoExt() {
        return product;
    }

    private void assignProduct(ProductInfoExt prod) {

        product = prod;
        if (product == null) {
            m_jSearch.setText(null);
            m_jBarcode1.setText(null);
            m_jReference1.setText(null);
        } else {
            m_jSearch.setText(product.getReference() + " - " + product.getName());
            m_jBarcode1.setText(product.getCode());
            m_jReference1.setText(product.getReference());
        } 
        
        fireSelectedProduct();
    }

    /**
     *
     */
    protected void fireSelectedProduct() {
        EventListener[] l = listeners.getListeners(ActionListener.class);
        ActionEvent e = null;
        for (int i = 0; i < l.length; i++) {
            if (e == null) {
                e = new ActionEvent(this, ActionEvent.ACTION_PERFORMED, "SELECTED");
            }
            ((ActionListener) l[i]).actionPerformed(e);	       
        }
    }     

    private void assignProductByCode() {
        try {
            ProductInfoExt prod = catalogService.getProductInfoByCode(m_jBarcode1.getText());
            if (prod == null) {
                com.openbravo.util.NotifyUtils.beep();
            }
            assignProduct(prod);
        } catch (BasicException eData) {
            MessageInf msg = new MessageInf(eData);
            msg.show(this);
            assignProduct(null);
        }
    }

    private void assignProductByReference() {
        try {
            ProductInfoExt prod = catalogService.getProductInfoByReference(m_jReference1.getText());
            if (prod == null) {
                com.openbravo.util.NotifyUtils.beep();
            }
            assignProduct(prod);
        } catch (BasicException eData) {
            MessageInf msg = new MessageInf(eData);
            msg.show(this);
            assignProduct(null);
        }
    }
   
    private JButton Enter1;
    private JButton Enter2;
    private JLabel jLabel6;
    private JLabel jLabel7;
    private JTextField m_jBarcode1;
    private JTextField m_jReference1;
    private JTextField m_jSearch;
    private JButton search;

    JTextField getReferenceField() {
        return m_jReference1;
    }

    JTextField getBarcodeField() {
        return m_jBarcode1;
    }

    JTextField getSearchField() {
        return m_jSearch;
    }

    JButton getReferenceButton() {
        return Enter1;
    }

    JButton getBarcodeButton() {
        return Enter2;
    }

    JButton getSearchButton() {
        return search;
    }

    private void initComponents() {
        jLabel6 = new JLabel();
        m_jReference1 = new JTextField();
        Enter1 = new JButton();
        jLabel7 = new JLabel();
        m_jBarcode1 = new JTextField();
        Enter2 = new JButton();
        m_jSearch = new JTextField();
        search = new JButton();

        setName("kriolos:panels:auxiliar-filter");
        setFont(new Font("Arial", Font.PLAIN, 12));
        setPreferredSize(new Dimension(750, 130));

        jLabel6.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel6.setText(AppLocal.getIntString("label.prodref"));
        jLabel6.setMaximumSize(new Dimension(50, 20));
        jLabel6.setMinimumSize(new Dimension(50, 20));
        jLabel6.setPreferredSize(new Dimension(100, 30));

        m_jReference1.setName("kriolos:panels:auxiliar-reference");
        m_jReference1.setFont(new Font("Arial", Font.PLAIN, 12));
        m_jReference1.setPreferredSize(new Dimension(150, 30));
        m_jReference1.addActionListener(evt -> assignProductByReference());

        Enter1.setName("kriolos:panels:auxiliar-reference-button");
        Enter1.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/products24.png")));
        Enter1.setToolTipText("Enter Product ID");
        Enter1.setPreferredSize(new Dimension(80, 45));
        Enter1.addActionListener(evt -> assignProductByReference());

        jLabel7.setFont(new Font("Arial", Font.PLAIN, 14));
        jLabel7.setText(AppLocal.getIntString("label.prodbarcode"));
        jLabel7.setPreferredSize(new Dimension(110, 30));

        m_jBarcode1.setName("kriolos:panels:auxiliar-barcode");
        m_jBarcode1.setFont(new Font("Arial", Font.PLAIN, 14));
        m_jBarcode1.setPreferredSize(new Dimension(150, 30));
        m_jBarcode1.addActionListener(evt -> assignProductByCode());

        Enter2.setName("kriolos:panels:auxiliar-barcode-button");
        Enter2.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/barcode.png")));
        Enter2.setToolTipText("Get Barcode");
        Enter2.setPreferredSize(new Dimension(80, 45));
        Enter2.addActionListener(evt -> assignProductByCode());

        m_jSearch.setName("kriolos:panels:auxiliar-search-field");
        m_jSearch.setEditable(false);
        m_jSearch.setFont(new Font("Arial", Font.PLAIN, 14));
        m_jSearch.setCursor(new Cursor(Cursor.DEFAULT_CURSOR));
        m_jSearch.setFocusable(false);
        m_jSearch.setPreferredSize(new Dimension(70, 30));
        m_jSearch.setRequestFocusEnabled(false);

        search.setName("kriolos:panels:auxiliar-search-button");
        search.setIcon(new ImageIcon(getClass().getResource("/com/openbravo/images/search24.png")));
        search.setToolTipText("Search Products");
        search.setPreferredSize(new Dimension(80, 45));
        search.addActionListener(evt -> assignProduct(
                JProductFinderPanel.showMessage(this, this.appView, JProductFinderPanel.PRODUCT_NORMAL)));

        GroupLayout layout = new GroupLayout(this);
        setLayout(layout);
        layout.setHorizontalGroup(
                layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                        .addGroup(layout.createSequentialGroup()
                                                .addComponent(jLabel6, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                                .addComponent(m_jReference1, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                        .addComponent(m_jSearch, GroupLayout.PREFERRED_SIZE, 260, GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                        .addComponent(search, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                        .addGroup(layout.createSequentialGroup()
                                                .addComponent(Enter1, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                .addGap(22, 22, 22)
                                                .addComponent(jLabel7, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                                .addComponent(m_jBarcode1, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                                                .addComponent(Enter2, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)))
                                .addContainerGap())
        );
        layout.setVerticalGroup(
                layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                        .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                                .addComponent(m_jBarcode1, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                .addComponent(jLabel7, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))
                                        .addGroup(layout.createSequentialGroup()
                                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                                        .addComponent(Enter2, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                        .addComponent(Enter1, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                        .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                                                .addComponent(jLabel6, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                                .addComponent(m_jReference1, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)))
                                                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                                                        .addComponent(search, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                                                        .addComponent(m_jSearch, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE))))
                                .addContainerGap())
        );

        getAccessibleContext().setAccessibleName("By product");
    }

    public CatalogService getCatalogService() {
        return catalogService;
    }

    @Deprecated
    public DataLogicPIM getDataLogicPIM() {
        return dataLogicPIM;
    }

}
