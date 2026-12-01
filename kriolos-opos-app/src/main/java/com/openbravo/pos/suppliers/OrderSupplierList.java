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
package com.openbravo.pos.suppliers;

import com.openbravo.basic.AppLocal;
import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.MessageInf;
import com.openbravo.data.loader.ImageUtils;
import com.openbravo.pos.businesspartner.TicketSelector;
import com.openbravo.pos.catalog.JCatalogTab;
import com.openbravo.pos.panels.AppView;
import com.openbravo.pos.sales.SharedTicketInfo;
import com.openbravo.pos.sales.SharedTicketService;
import com.openbravo.pos.sales.TicketsEditor;
import com.openbravo.pos.ticket.TicketInfo;
import com.openbravo.util.ThumbNailBuilder;

import javax.swing.ImageIcon;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.event.EventListenerList;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;
import java.io.Serial;
import java.util.Comparator;
import java.util.EventListener;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Programmatic Swing panel displaying shared-ticket supplier orders for selection.
 */
public class OrderSupplierList extends JPanel implements TicketSelector {

    protected static final Logger LOGGER = Logger.getLogger("com.openbravo.pos.suppliers.SuppliersList");

    @Serial
    private static final long serialVersionUID = 1L;

    protected AppView application;
    private String currentTicket;
    protected TicketsEditor panelticket;
    protected EventListenerList listeners = new EventListenerList();
    private final SupplierService supplierService;
    private final SharedTicketService sharedTicketService;

    private JPanel jPanelSuppliers;

    public OrderSupplierList(SupplierService supplierService, AppView app, TicketsEditor panelticket) {
        this(supplierService, app, panelticket, app != null ? app.getBean(SharedTicketService.class) : null);
    }

    public OrderSupplierList(SupplierService supplierService, AppView app, TicketsEditor panelticket, SharedTicketService sharedTicketService) {
        this.application = app;
        this.panelticket = panelticket;
        this.supplierService = supplierService;
        this.sharedTicketService = sharedTicketService != null
                ? sharedTicketService
                : (app != null ? app.getBean(SharedTicketService.class) : null);

        initComponents();
        initDomainAdapters();
    }

    @Deprecated
    public OrderSupplierList(DataLogicSuppliers dlSuppliers, AppView app, TicketsEditor panelticket) {
        this((SupplierService) dlSuppliers, app, panelticket);
    }

    @Deprecated
    public OrderSupplierList(DataLogicSuppliers dlSuppliers, AppView app, TicketsEditor panelticket, SharedTicketService sharedTicketService) {
        this((SupplierService) dlSuppliers, app, panelticket, sharedTicketService);
    }

    @Deprecated
    public DataLogicSuppliers getDataLogicSuppliers() {
        return supplierService instanceof DataLogicSuppliers ? (DataLogicSuppliers) supplierService : null;
    }

    private void initDomainAdapters() {
        setName("kriolos:suppliers:order-list-panel");
        jPanelSuppliers.setName("kriolos:suppliers:order-list-container");
    }

    public SupplierService getSupplierService() {
        return supplierService;
    }

    @Override
    public Component getComponent() {
        return this;
    }

    public JPanel getSuppliersPanel() {
        return jPanelSuppliers;
    }

    public void reloadSuppliers() throws BasicException {
        loadSuppliers();
    }

    public void loadSuppliers() throws BasicException {
        SwingUtilities.invokeLater(() -> {
            var flowTab = new JCatalogTab();

            jPanelSuppliers.removeAll();
            jPanelSuppliers.add(flowTab);

            List<SupplierInfoExt> suppliers = null;
            List<SharedTicketInfo> ticketList = null;

            long time = System.currentTimeMillis();

            try {
                LOGGER.log(Level.INFO, "Time of getSuppliersWithOutImage {0}", (System.currentTimeMillis() - time));
                time = System.currentTimeMillis();

                if (sharedTicketService != null) {
                    ticketList = sharedTicketService.getSharedTicketList();
                }
                LOGGER.log(Level.INFO, "Time of getSharedTicketList {0}", (System.currentTimeMillis() - time));
                time = System.currentTimeMillis();
            } catch (BasicException ex) {
                LOGGER.log(Level.SEVERE, null, ex);
            }

            Map<SharedTicketInfo, SupplierInfoExt> orderMap = mapSharedTicket(ticketList, suppliers);
            var bvc = new SupplierComparator(orderMap);
            var sortedMap = new TreeMap<SharedTicketInfo, SupplierInfoExt>(bvc);
            sortedMap.putAll(orderMap);

            LOGGER.log(Level.INFO, "Time of orderMap {0}", (System.currentTimeMillis() - time));
            time = System.currentTimeMillis();

            for (Map.Entry<SharedTicketInfo, SupplierInfoExt> entry : sortedMap.entrySet()) {
                SharedTicketInfo ticket = entry.getKey();

                String name = ticket.getName();
                BufferedImage image = ImageUtils.getImageFromClasspath("/com/openbravo/images/no_image.png");
                String username;
                if (name.indexOf("[") != 0) {
                    username = name.substring(0, name.indexOf("[") - 1);
                    username = username.replace("-", "");
                } else {
                    username = "unknown";
                }
                String orderId = name.substring(name.indexOf("["), name.indexOf("]") + 1);
                String text = username.trim() + " : " + orderId.trim();
                String htmltext = "<html><center>" + username.trim() + "<br> " + orderId.trim() + "</center></html>";

                final var tnbbutton = new ThumbNailBuilder(90, 98, image);
                var icon = new ImageIcon(tnbbutton.getThumbNail());
                flowTab.addButton(
                        icon,
                        new SelectedSupplierAction(ticket.getId()),
                        htmltext,
                        text);
            }
            LOGGER.log(Level.INFO, "Time of finished loadSupplierOrders {0}", (System.currentTimeMillis() - time));
        });
    }

    private Map<SharedTicketInfo, SupplierInfoExt> mapSharedTicket(List<SharedTicketInfo> ticketList, List<SupplierInfoExt> suppliers) {
        var orderMap = new HashMap<SharedTicketInfo, SupplierInfoExt>();
        if (ticketList == null) {
            return orderMap;
        }

        for (SharedTicketInfo sharedTicketInfo : ticketList) {
            String ticketName = sharedTicketInfo.getName().trim();

            if (ticketName.contains("[") && ticketName.contains("]")) {
                if (ticketName.startsWith("[")) {
                    orderMap.put(sharedTicketInfo, null);
                } else if (suppliers != null && !suppliers.isEmpty()) {
                    for (SupplierInfoExt supplier : suppliers) {
                        if (supplier != null) {
                            String name = supplier.getName().trim();
                            if (ticketName.startsWith(name)) {
                                orderMap.put(sharedTicketInfo, supplier);
                                break;
                            }
                        }
                    }
                }
            }
        }

        return orderMap;
    }

    @Override
    public void setComponentEnabled(boolean value) {
        jPanelSuppliers.setEnabled(value);

        synchronized (jPanelSuppliers.getTreeLock()) {
            int compCount = jPanelSuppliers.getComponentCount();
            for (int i = 0; i < compCount; i++) {
                jPanelSuppliers.getComponent(i).setEnabled(value);
            }
        }
        this.setEnabled(value);
    }

    @Override
    public void addActionListener(ActionListener actionListener) {
        listeners.add(ActionListener.class, actionListener);
    }

    @Override
    public void removeActionListener(ActionListener actionListener) {
        listeners.remove(ActionListener.class, actionListener);
    }

    private void setActiveTicket(String id) throws BasicException {
        currentTicket = panelticket.getActiveTicket().getId();

        TicketInfo ticket = sharedTicketService.getSharedTicket(id);
        if (ticket == null) {
            throw new BasicException(AppLocal.getIntString("message.noticket"));
        } else {
            sharedTicketService.deleteSharedTicket(id);
            currentTicket = id;
            panelticket.setActiveTicket(ticket, null);
            fireTicketSelectionChanged(ticket.getId());
        }
    }

    private void fireTicketSelectionChanged(String ticketId) {
        EventListener[] l = listeners.getListeners(ActionListener.class);
        ActionEvent e = null;
        for (EventListener l1 : l) {
            if (e == null) {
                e = new ActionEvent(this, ActionEvent.ACTION_PERFORMED, ticketId);
            }
            ((ActionListener) l1).actionPerformed(e);
        }
    }

    @Override
    public void loadPartners() throws BasicException {
        throw new UnsupportedOperationException("Not supported yet.");
    }

    private class SelectedSupplierAction implements ActionListener {

        private final String ticketId;

        public SelectedSupplierAction(String ticketId) {
            this.ticketId = ticketId;
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            try {
                if (ticketId != null) {
                    setActiveTicket(ticketId);
                }
            } catch (BasicException ex) {
                new MessageInf(ex).show(OrderSupplierList.this);
            }
        }
    }

    static class SupplierComparator implements Comparator<SharedTicketInfo> {

        private final Map<SharedTicketInfo, SupplierInfoExt> base;

        public SupplierComparator(Map<SharedTicketInfo, SupplierInfoExt> base) {
            this.base = base;
        }

        @Override
        public int compare(SharedTicketInfo a, SharedTicketInfo b) {
            SupplierInfoExt supA = base.get(a);
            SupplierInfoExt supB = base.get(b);
            String nameA = supA != null && supA.getName() != null ? supA.getName() : "";
            String nameB = supB != null && supB.getName() != null ? supB.getName() : "";

            return nameA.compareToIgnoreCase(nameB) < 0 ? -1 : 1;
        }
    }

    private void initComponents() {
        setMinimumSize(new Dimension(256, 560));
        setPreferredSize(new Dimension(256, 560));
        setLayout(new BorderLayout());

        jPanelSuppliers = new JPanel(new CardLayout());
        jPanelSuppliers.setFont(new Font("Arial", Font.PLAIN, 14));
        add(jPanelSuppliers, BorderLayout.CENTER);
    }
}
