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

package com.openbravo.pos.inventory;

import com.openbravo.basic.BasicException;
import com.openbravo.data.user.EditorListener;
import com.openbravo.data.user.EditorRecord;
import com.openbravo.data.user.ListProviderCreator;
import com.openbravo.data.user.DefaultSaveProvider;
import com.openbravo.pos.catalog.CatalogService;
import com.openbravo.basic.AppLocal;
import com.openbravo.pos.panels.JPanelTable2;
import com.openbravo.pos.pim.DataLogicPIM;
import com.openbravo.pos.scanpal2.DeviceScanner;
import com.openbravo.pos.ticket.ProductFilter;

import java.awt.Component;
import javax.swing.JButton;

/**
 *
 * @author JG uniCenta
 *
 */
@SuppressWarnings("removal")
public class ProductsPanel extends JPanelTable2 implements EditorListener {
    private static final long serialVersionUID = 1L;

    private ProductsEditor jeditor;
    private ProductFilter jproductfilter = null;        
    
    private CatalogService catalogService;
    private DataLogicPIM dataLogicPIM = null;
    
    public ProductsPanel() {
    }
    
    /**
     *
     */
    @Override
    protected void init() {   
        catalogService = app.getBean(CatalogService.class);
        dataLogicPIM = (catalogService instanceof DataLogicPIM) ? (DataLogicPIM) catalogService : null;
        
        jproductfilter = new ProductFilter();     
        jproductfilter.init(app);

        row = catalogService.getProductsRow();

        lpr = catalogService.getProductListProvider();

        spr = catalogService.getProductSaveProvider();
        
        jeditor = new ProductsEditor(app, dirty);       
    }
    
    /**
     *
     * @return value
     */
    @Override
    public EditorRecord<?> getEditor() {
        return jeditor;
    }
    
    /**
     *
     * 
    @Override
    public Component getFilter() {
        return jproductfilter.getComponent();
    }*/

    /**
     *
     * @return btnScanPal
     */
    @Override
    public Component getToolbarExtras() {
        
        JButton btnScanPal = new JButton();
        btnScanPal.setText("ScanPal");
        btnScanPal.setVisible(app.hasScanner());
        btnScanPal.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnScanPalActionPerformed(evt);
            }
        });      
        
        return btnScanPal;
    }
    
    private void btnScanPalActionPerformed(java.awt.event.ActionEvent evt) {                                           
  
        JUploadProductsPanel.showMessage(this, bd);
    }

    /**
     *
     * @return value
     */
    @Override
    public String getTitle() {
        return AppLocal.getIntString("Menu.Products");
    }

    /**
     *
     * @throws BasicException
     */
    @Override
    public void activate() throws BasicException {
        
        jeditor.activate(); 
        jproductfilter.activate();
        
        super.activate();
    }

    /**
     *
     * @param value
     */
    public CatalogService getCatalogService() {
        return catalogService;
    }

    @Deprecated
    public DataLogicPIM getDataLogicPIM() {
        return dataLogicPIM;
    }

    @Override
    public void updateValue(Object value) {
    }    
}