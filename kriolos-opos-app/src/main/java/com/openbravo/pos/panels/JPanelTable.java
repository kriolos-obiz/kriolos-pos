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

import com.openbravo.basic.AppLocal;
import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.JCounter;
import com.openbravo.data.gui.JLabelDirty;
import com.openbravo.data.gui.JListNavigator;
import com.openbravo.data.gui.JNavigator;
import com.openbravo.data.gui.JSaver;
import com.openbravo.data.gui.MessageInf;
import com.openbravo.data.loader.ComparatorCreator;
import com.openbravo.data.loader.Vectorer;
import com.openbravo.data.user.BrowsableEditableData;
import com.openbravo.data.user.DirtyManager;
import com.openbravo.data.user.EditorRecord;
import com.openbravo.data.user.ListProvider;
import com.openbravo.data.user.SaveProvider;
import com.openbravo.pos.container.BeanFactoryApp;
import com.openbravo.pos.container.BeanFactoryException;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.ListCellRenderer;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.Serial;
import java.util.logging.Logger;

/**
 * Abstract programmatic Swing base panel for CRUD master-detail table views.
 */
public abstract class JPanelTable extends JPanel implements JPanelView, BeanFactoryApp {

    @Serial
    private static final long serialVersionUID = 1L;
    private static final Logger LOGEER = Logger.getLogger(JPanelTable.class.getName());

    protected BrowsableEditableData<?> bd;
    protected DirtyManager dirty;
    protected AppView app;

    private JPanel container;
    private JPanel toolbar;

    public JPanelTable() {
        initComponents();
        initDomainAdapters();
    }

    private void initDomainAdapters() {
        setName("kriolos:panels:table-panel");
        container.setName("kriolos:panels:table-container");
        toolbar.setName("kriolos:panels:table-toolbar");
    }

    @Override
    public void init(AppView app) throws BeanFactoryException {
        LOGEER.info("Init JPanelTable");
        this.app = app;
        dirty = new DirtyManager();
        bd = null;
        init();
    }

    @Override
    public Object getBean() {
        return this;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private BrowsableEditableData<?> createBrowsableEditableData() {
        return new BrowsableEditableData(getListProvider(), getSaveProvider(), getEditor(), dirty);
    }

    private void startNavigation() {
        if (bd == null) {
            bd = createBrowsableEditableData();

            Component c = getFilter();
            if (c != null) {
                c.applyComponentOrientation(getComponentOrientation());
                add(c, BorderLayout.NORTH);
            }

            c = getEditor().getComponent();
            if (c != null) {
                c.applyComponentOrientation(getComponentOrientation());
                container.add(c, BorderLayout.CENTER);
            }

            ListCellRenderer<?> cr = getListCellRenderer();
            if (cr != null) {
                var nl = new JListNavigator(bd);
                nl.applyComponentOrientation(getComponentOrientation());
                nl.setCellRenderer(cr);
                container.add(nl, BorderLayout.LINE_START);
            }

            c = getToolbarExtras();
            if (c != null) {
                c.applyComponentOrientation(getComponentOrientation());
                toolbar.add(c);
            }

            c = new JLabelDirty(dirty);
            c.applyComponentOrientation(getComponentOrientation());
            toolbar.add(c);

            c = new JCounter(bd);
            c.applyComponentOrientation(getComponentOrientation());
            toolbar.add(c);

            c = new JNavigator(bd, getVectorer(), getComparatorCreator());
            c.applyComponentOrientation(getComponentOrientation());
            toolbar.add(c);

            c = new JSaver(bd);
            c.applyComponentOrientation(getComponentOrientation());
            toolbar.add(c);

            container.revalidate();
            container.repaint();
            revalidate();
            repaint();
        }
    }

    public Component getToolbarExtras() {
        return null;
    }

    public Component getFilter() {
        return null;
    }

    protected abstract void init();

    public abstract EditorRecord<?> getEditor();

    public abstract ListProvider<?> getListProvider();

    public abstract SaveProvider<?> getSaveProvider();

    public Vectorer<?> getVectorer() {
        return null;
    }

    public ComparatorCreator<?> getComparatorCreator() {
        return null;
    }

    public ListCellRenderer<?> getListCellRenderer() {
        return null;
    }

    @Override
    public JComponent getComponent() {
        return this;
    }

    public JPanel getContainer() {
        return container;
    }

    public JPanel getToolbar() {
        return toolbar;
    }

    @Override
    public void activate() throws BasicException {
        LOGEER.info("Call active");
        startNavigation();
        bd.actionLoad();
    }

    @Override
    public boolean deactivate() {
        if (bd == null) {
            return true;
        }
        try {
            return bd.actionClosingForm(this);
        } catch (BasicException eD) {
            var msg = new MessageInf(MessageInf.SGN_NOTICE, AppLocal.getIntString("message.CannotMove"), eD);
            msg.show(this);
            return false;
        }
    }

    private void initComponents() {
        setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        setLayout(new BorderLayout());

        container = new JPanel(new BorderLayout());
        container.setFont(new Font("Arial", Font.PLAIN, 12));

        toolbar = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 5));
        container.add(toolbar, BorderLayout.NORTH);

        add(container, BorderLayout.CENTER);
    }
}
