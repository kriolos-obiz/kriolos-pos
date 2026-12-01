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
package com.openbravo.pos.customers;

import com.openbravo.basic.AppLocal;
import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.MessageInf;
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
import java.awt.Image;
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
 * Programmatic Swing panel displaying shared-ticket customer orders for selection.
 */
public class OrderCustomerList extends JPanel implements TicketSelector {

    protected static final Logger LOGGER = Logger.getLogger("com.openbravo.pos.customers.OrderCustomerList");

    @Serial
    private static final long serialVersionUID = 1L;

    protected AppView application;
    private String currentTicket;
    protected TicketsEditor panelticket;
    protected EventListenerList listeners = new EventListenerList();
    private final CustomerService customerService;
    private final SharedTicketService sharedTicketService;
    private final ThumbNailBuilder thumbNailBuilderWithDefault;

    private JPanel jPanelCustomers;

    public OrderCustomerList(CustomerService customerService, AppView app, TicketsEditor panelticket) {
        this(customerService, app, panelticket, app != null ? app.getBean(SharedTicketService.class) : null);
    }

    public OrderCustomerList(CustomerService customerService, AppView app, TicketsEditor panelticket, SharedTicketService sharedTicketService) {
        this.application = app;
        this.panelticket = panelticket;
        this.customerService = customerService;
        this.sharedTicketService = sharedTicketService != null
                ? sharedTicketService
                : (app != null ? app.getBean(SharedTicketService.class) : null);
        this.thumbNailBuilderWithDefault = new ThumbNailBuilder(90, 98, "com/openbravo/images/customer.png");
        initComponents();
        initDomainAdapters();
    }

    @Deprecated
    public OrderCustomerList(DataLogicCustomers dlCustomers, AppView app, TicketsEditor panelticket) {
        this((CustomerService) dlCustomers, app, panelticket);
    }

    private void initDomainAdapters() {
        setName("kriolos:customers:order-list-panel");
        jPanelCustomers.setName("kriolos:customers:order-list-container");
    }

    @Override
    public Component getComponent() {
        return this;
    }

    public JPanel getCustomersPanel() {
        return jPanelCustomers;
    }

    public void reloadCustomers() throws BasicException {
        loadPartners();
    }

    @Override
    public void loadPartners() throws BasicException {
        SwingUtilities.invokeLater(() -> {
            final var flowTab = new JCatalogTab();

            jPanelCustomers.removeAll();
            jPanelCustomers.add(flowTab);

            List<CustomerInfoExt> customers = null;
            List<SharedTicketInfo> ticketList = null;

            long currentTime = System.currentTimeMillis();
            try {
                LOGGER.log(Level.INFO, "Time of getCustomersWithOutImage {0}", (System.currentTimeMillis() - currentTime));
                currentTime = System.currentTimeMillis();

                if (sharedTicketService != null) {
                    ticketList = sharedTicketService.getSharedTicketList();
                }
                LOGGER.log(Level.INFO, "Time of getSharedTicketList {0}", (System.currentTimeMillis() - currentTime));
                currentTime = System.currentTimeMillis();
            } catch (BasicException ex) {
                LOGGER.log(Level.SEVERE, null, ex);
            }

            Map<SharedTicketInfo, CustomerInfoExt> orderMap = mapSharedTicket(ticketList, customers);

            var bvc = new CustomerComparator(orderMap);
            var sortedMap = new TreeMap<SharedTicketInfo, CustomerInfoExt>(bvc);
            sortedMap.putAll(orderMap);

            currentTime = System.currentTimeMillis();

            for (Map.Entry<SharedTicketInfo, CustomerInfoExt> entry : sortedMap.entrySet()) {
                SharedTicketInfo ticket = entry.getKey();
                CustomerInfoExt customer = entry.getValue();

                if (customer != null && customerService != null) {
                    String ticketName = ticket.getName();
                    Image thumbImage = thumbNailBuilderWithDefault.getThumbNail();
                    try {
                        BufferedImage image = customerService.getCustomerInfo(customer.getId()).getImage();
                        if (image != null) {
                            thumbImage = thumbNailBuilderWithDefault.getThumbNail(image);
                        }
                    } catch (BasicException ex) {
                        LOGGER.log(Level.WARNING, "Exception on getting entity image", ex);
                    }

                    var icon = new ImageIcon(thumbImage);
                    flowTab.addButton(
                            icon,
                            new SelectedCustomerAction(ticket.getId()),
                            ticketName,
                            ticketName);
                }
            }
            LOGGER.log(Level.INFO, "Time of finished loadCustomerOrders {0}", (System.currentTimeMillis() - currentTime));
        });
    }

    private Map<SharedTicketInfo, CustomerInfoExt> mapSharedTicket(List<SharedTicketInfo> ticketList, List<CustomerInfoExt> customers) {
        var orderMap = new HashMap<SharedTicketInfo, CustomerInfoExt>();
        if (ticketList == null) {
            return orderMap;
        }

        for (SharedTicketInfo sharedTicketInfo : ticketList) {
            String ticketName = sharedTicketInfo.getName().trim();

            if (ticketName.contains("[") && ticketName.contains("]")) {
                if (ticketName.startsWith("[")) {
                    orderMap.put(sharedTicketInfo, null);
                } else if (customers != null && !customers.isEmpty()) {
                    for (CustomerInfoExt customer : customers) {
                        if (customer != null) {
                            String name = customer.getName().trim();
                            if (ticketName.startsWith(name)) {
                                orderMap.put(sharedTicketInfo, customer);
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
        jPanelCustomers.setEnabled(value);

        synchronized (jPanelCustomers.getTreeLock()) {
            int compCount = jPanelCustomers.getComponentCount();
            for (int i = 0; i < compCount; i++) {
                jPanelCustomers.getComponent(i).setEnabled(value);
            }
        }
        this.setEnabled(value);
    }

    @Override
    public void addActionListener(ActionListener l) {
        listeners.add(ActionListener.class, l);
    }

    @Override
    public void removeActionListener(ActionListener l) {
        listeners.remove(ActionListener.class, l);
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

    private class SelectedCustomerAction implements ActionListener {

        private final String ticketId;

        public SelectedCustomerAction(String ticketId) {
            this.ticketId = ticketId;
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            try {
                if (ticketId != null) {
                    setActiveTicket(ticketId);
                }
            } catch (BasicException ex) {
                new MessageInf(ex).show(OrderCustomerList.this);
            }
        }
    }

    static class CustomerComparator implements Comparator<SharedTicketInfo> {

        private final Map<SharedTicketInfo, CustomerInfoExt> base;

        public CustomerComparator(Map<SharedTicketInfo, CustomerInfoExt> base) {
            this.base = base;
        }

        @Override
        public int compare(SharedTicketInfo a, SharedTicketInfo b) {
            CustomerInfoExt custA = base.get(a);
            CustomerInfoExt custB = base.get(b);
            String nameA = custA != null && custA.getName() != null ? custA.getName() : "";
            String nameB = custB != null && custB.getName() != null ? custB.getName() : "";

            return nameA.compareToIgnoreCase(nameB) < 0 ? -1 : 1;
        }
    }

    private void initComponents() {
        setMinimumSize(new Dimension(256, 560));
        setPreferredSize(new Dimension(256, 560));
        setLayout(new BorderLayout());

        jPanelCustomers = new JPanel(new CardLayout());
        jPanelCustomers.setFont(new Font("Arial", Font.PLAIN, 14));
        add(jPanelCustomers, BorderLayout.CENTER);
    }
}
