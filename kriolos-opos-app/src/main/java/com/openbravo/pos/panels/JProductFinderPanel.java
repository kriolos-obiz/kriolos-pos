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

package com.openbravo.pos.panels;

import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.modal.PosUIModal;
import com.openbravo.data.gui.JImageViewer;
import com.openbravo.data.user.ListProvider;
import com.openbravo.data.user.ListProviderCreator;
import com.openbravo.editor.JEditorKeys;
import com.openbravo.pos.catalog.CatalogService;
import com.openbravo.basic.AppLocal;
import com.openbravo.pos.pim.DataLogicPIM;
import com.openbravo.pos.ticket.ProductFilterSales;
import com.openbravo.pos.ticket.ProductInfoExt;
import com.openbravo.pos.ticket.ProductRenderer;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.Serial;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.AbstractListModel;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.event.ListSelectionEvent;

/**
 * Panel-First modal for searching and selecting products, managed via {@link PosUIModal}.
 * Fully modernized with pure programmatic Swing layout (zero NetBeans form coupling).
 *
 * @author KriolOS
 */
@SuppressWarnings({"deprecation", "rawtypes", "removal", "unchecked"})
public class JProductFinderPanel extends JPanel {

    @Serial
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(JProductFinderPanel.class.getName());

    public static final int PRODUCT_ALL = 0;
    public static final int PRODUCT_NORMAL = 1;
    public static final int PRODUCT_AUXILIAR = 2;
    public static final int PRODUCT_BUNDLE = 3;

    private ProductInfoExt m_ReturnProduct;
    private ListProvider lpr;
    private CatalogService catalogService;
    private DataLogicPIM dataLogicPIM;
    private PosUIModal modalContext;

    // Visual Controls
    private JPanel m_jProductSelect;
    private JButton jButton3; // Execute filter
    private JList<ProductInfoExt> jListProducts;
    private JScrollPane jScrollPane1;
    private JEditorKeys m_jKeys;
    private JImageViewer jImageViewerProduct;
    private JButton jcmdCancel;
    private JButton jcmdOK;

    public JProductFinderPanel() {
        initComponents();
        initDomainAdapters();
    }

    public JProductFinderPanel(AppView app, int productsType) {
        initComponents();
        init(app, productsType);
        initDomainAdapters();
    }

    private void initDomainAdapters() {
        setName("kriolos:products:finder-panel");
        jButton3.setName("kriolos:products:btn-execute");
        jcmdOK.setName("kriolos:products:btn-ok");
        jcmdCancel.setName("kriolos:products:btn-cancel");
        jListProducts.setName("kriolos:products:list-products");
        m_jKeys.setName("kriolos:products:keys");
        jImageViewerProduct.setName("kriolos:products:image-viewer");
        m_jProductSelect.setName("kriolos:products:filter-container");
    }

    public void setModalContext(PosUIModal modalContext) {
        this.modalContext = modalContext;
    }

    public ProductInfoExt getSelectedProduct() {
        return m_ReturnProduct;
    }

    public static ProductInfoExt showMessage(Component parent, AppView app) {
        return showMessage(parent, app, PRODUCT_ALL);
    }

    public static ProductInfoExt showMessage(Component parent, AppView app, int productsType) {
        JProductFinderPanel panel = new JProductFinderPanel();
        panel.init(app, productsType);
        panel.initDomainAdapters();

        PosUIModal modal = PosUIModal.create(parent, panel)
                .setTitle(AppLocal.getIntString("form.productslist"))
                .setPreferredSize(new Dimension(758, 634))
                .setModal(true)
                .setResizable(true);

        panel.setModalContext(modal);
        modal.show();

        return panel.getSelectedProduct();
    }

    public void init(AppView app, int productsType) {
        if (app == null) {
            return;
        }

        catalogService = app.getBean(CatalogService.class);
        dataLogicPIM = (catalogService instanceof DataLogicPIM) ? (DataLogicPIM) catalogService : null;

        jScrollPane1.getVerticalScrollBar().setPreferredSize(new Dimension(35, 35));
        jScrollPane1.getHorizontalScrollBar().setPreferredSize(new Dimension(35, 35));

        ProductFilterSales jproductfilter = new ProductFilterSales(app, m_jKeys);
        jproductfilter.activate();
        jproductfilter.setPreferredSize(new Dimension(440, 240));
        m_jProductSelect.add(jproductfilter, BorderLayout.CENTER);
        m_jProductSelect.revalidate();
        m_jProductSelect.repaint();

        if (catalogService != null) {
            switch (productsType) {
                case PRODUCT_NORMAL -> lpr = new ListProviderCreator(catalogService.getProductListNormal(), jproductfilter);
                case PRODUCT_AUXILIAR -> lpr = new ListProviderCreator(catalogService.getProductListAuxiliar(), jproductfilter);
                default -> lpr = new ListProviderCreator(catalogService.getProductList(), jproductfilter);
            }
        }

        jListProducts.setCellRenderer(new ProductRenderer());

        if (getRootPane() != null) {
            getRootPane().setDefaultButton(jcmdOK);
        }
        m_ReturnProduct = null;
        revalidate();
        repaint();
    }

    public void executeSearch() {
        if (lpr == null) {
            return;
        }

        try {
            jListProducts.setModel(new MyListData(lpr.loadData()));
            if (jListProducts.getModel().getSize() > 0) {
                jListProducts.setSelectedIndex(0);
            }
        } catch (BasicException e) {
            LOGGER.log(Level.WARNING, "Exception during product search", e);
        }
    }

    private static class MyListData extends AbstractListModel<ProductInfoExt> {

        @Serial
        private static final long serialVersionUID = 1L;

        private final List<ProductInfoExt> m_data;

        public MyListData(List data) {
            m_data = data != null ? data : new ArrayList<>();
        }

        @Override
        public ProductInfoExt getElementAt(int index) {
            return m_data.get(index);
        }

        @Override
        public int getSize() {
            return m_data.size();
        }
    }

    private void initComponents() {
        setLayout(new BorderLayout());

        // West Area: Filter and Products List
        var westContainer = new JPanel(new BorderLayout());
        westContainer.setPreferredSize(new Dimension(450, 0));

        // Top Filter Panel
        m_jProductSelect = new JPanel(new BorderLayout());

        var filterButtonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 5));
        jButton3 = new JButton();
        jButton3.setFont(new Font("Arial", Font.PLAIN, 12));
        var okIcon = getClass().getResource("/com/openbravo/images/ok.png");
        if (okIcon != null) {
            jButton3.setIcon(new ImageIcon(okIcon));
        }
        jButton3.setText(AppLocal.getIntString("button.executefilter"));
        jButton3.setToolTipText("Execute Filter");
        jButton3.setPreferredSize(new Dimension(110, 45));
        jButton3.addActionListener(this::jButton3ActionPerformed);
        filterButtonPanel.add(jButton3);

        m_jProductSelect.add(filterButtonPanel, BorderLayout.SOUTH);
        westContainer.add(m_jProductSelect, BorderLayout.NORTH);

        // List Panel
        var listContainer = new JPanel(new BorderLayout());
        listContainer.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        listContainer.setFont(new Font("Arial", Font.PLAIN, 12));
        listContainer.setPreferredSize(new Dimension(450, 140));

        jListProducts = new JList<>();
        jListProducts.setFont(new Font("Arial", Font.PLAIN, 12));
        jListProducts.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        jListProducts.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent evt) {
                jListProductsMouseClicked(evt);
            }
        });
        jListProducts.addListSelectionListener(this::jListProductsValueChanged);

        jScrollPane1 = new JScrollPane(jListProducts);
        jScrollPane1.setFont(new Font("Arial", Font.PLAIN, 12));
        jScrollPane1.setPreferredSize(new Dimension(400, 147));
        listContainer.add(jScrollPane1, BorderLayout.CENTER);

        westContainer.add(listContainer, BorderLayout.CENTER);
        add(westContainer, BorderLayout.WEST);

        // East Area: Keypad, Product Image Viewer, and Action Buttons
        var eastContainer = new JPanel(new BorderLayout());
        eastContainer.setPreferredSize(new Dimension(300, 0));

        m_jKeys = new JEditorKeys();
        m_jKeys.setPreferredSize(new Dimension(290, 300));
        eastContainer.add(m_jKeys, BorderLayout.NORTH);

        var imageContainer = new JPanel(new BorderLayout());
        imageContainer.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        jImageViewerProduct = new JImageViewer();
        jImageViewerProduct.setPreferredSize(new Dimension(288, 222));
        imageContainer.add(jImageViewerProduct, BorderLayout.CENTER);

        eastContainer.add(imageContainer, BorderLayout.CENTER);

        var actionButtonsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 5));

        jcmdCancel = new JButton();
        jcmdCancel.setFont(new Font("Arial", Font.PLAIN, 12));
        var cancelIcon = getClass().getResource("/com/openbravo/images/cancel.png");
        if (cancelIcon != null) {
            jcmdCancel.setIcon(new ImageIcon(cancelIcon));
        }
        jcmdCancel.setText(AppLocal.getIntString("button.cancel"));
        jcmdCancel.setMargin(new Insets(8, 16, 8, 16));
        jcmdCancel.setPreferredSize(new Dimension(110, 45));
        jcmdCancel.addActionListener(this::jcmdCancelActionPerformed);
        actionButtonsPanel.add(jcmdCancel);

        jcmdOK = new JButton();
        jcmdOK.setFont(new Font("Arial", Font.PLAIN, 12));
        if (okIcon != null) {
            jcmdOK.setIcon(new ImageIcon(okIcon));
        }
        jcmdOK.setText(AppLocal.getIntString("button.ok"));
        jcmdOK.setEnabled(false);
        jcmdOK.setMargin(new Insets(8, 16, 8, 16));
        jcmdOK.setPreferredSize(new Dimension(110, 45));
        jcmdOK.addActionListener(this::jcmdOKActionPerformed);
        actionButtonsPanel.add(jcmdOK);

        eastContainer.add(actionButtonsPanel, BorderLayout.PAGE_END);

        add(eastContainer, BorderLayout.EAST);
    }

    private void jListProductsMouseClicked(MouseEvent evt) {
        m_ReturnProduct = jListProducts.getSelectedValue();

        if (m_ReturnProduct != null) {
            jImageViewerProduct.setImage(m_ReturnProduct.getImage());
        }

        if (evt.getClickCount() == 2 && m_ReturnProduct != null) {
            if (modalContext != null) {
                modalContext.setResult(m_ReturnProduct);
                modalContext.close();
            }
        }
    }

    private void jcmdOKActionPerformed(ActionEvent evt) {
        m_ReturnProduct = jListProducts.getSelectedValue();
        if (modalContext != null) {
            modalContext.setResult(m_ReturnProduct);
            modalContext.close();
        }
    }

    private void jcmdCancelActionPerformed(ActionEvent evt) {
        m_ReturnProduct = null;
        if (modalContext != null) {
            modalContext.close();
        }
    }

    private void jListProductsValueChanged(ListSelectionEvent evt) {
        m_ReturnProduct = jListProducts.getSelectedValue();

        if (m_ReturnProduct != null) {
            jImageViewerProduct.setImage(m_ReturnProduct.getImage());
        }

        jcmdOK.setEnabled(jListProducts.getSelectedValue() != null);
    }

    private void jButton3ActionPerformed(ActionEvent evt) {
        executeSearch();
    }

    public CatalogService getCatalogService() {
        return catalogService;
    }

    @Deprecated
    public DataLogicPIM getDataLogicPIM() {
        return dataLogicPIM;
    }

    // Component Getters for Verification & Automation
    public JButton getBtnExecute() {
        return jButton3;
    }

    public JButton getCmdOK() {
        return jcmdOK;
    }

    public JButton getCmdCancel() {
        return jcmdCancel;
    }

    public JList<ProductInfoExt> getProductList() {
        return jListProducts;
    }

    public JEditorKeys getEditorKeys() {
        return m_jKeys;
    }

    public JImageViewer getImageViewer() {
        return jImageViewerProduct;
    }

    public JPanel getProductSelectPanel() {
        return m_jProductSelect;
    }

    public ListProvider<?> getListProvider() {
        return lpr;
    }

    public void setListProvider(ListProvider lpr) {
        this.lpr = lpr;
    }
}
