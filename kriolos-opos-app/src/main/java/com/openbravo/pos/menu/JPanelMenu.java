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

package com.openbravo.pos.menu;

import com.openbravo.basic.BasicException;
import com.openbravo.pos.panels.JPanelView;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.Serial;

/**
 * Programmatic Swing panel rendering hierarchical menu groups and entries.
 */
public class JPanelMenu extends JPanel implements JPanelView {

    @Serial
    private static final long serialVersionUID = 1L;

    private final MenuDefinition m_menu;
    private boolean created = false;
    private JPanel currententrypanel = null;
    private JPanel menucontainer;

    public JPanelMenu(MenuDefinition menu) {
        m_menu = menu;
        created = false;
        initComponents();
        initDomainAdapters();
    }

    private void initDomainAdapters() {
        setName("kriolos:menu:panel-menu");
        menucontainer.setName("kriolos:menu:container");
    }

    @Override
    public JComponent getComponent() {
        return this;
    }

    @Override
    public String getTitle() {
        return m_menu.getTitle();
    }

    @Override
    public void activate() throws BasicException {
        if (!created) {
            for (int i = 0; i < m_menu.countMenuElements(); i++) {
                MenuElement menuitem = m_menu.getMenuElement(i);
                menuitem.addComponent(this);
            }
            created = true;
        }
    }

    @Override
    public boolean deactivate() {
        return true;
    }

    public void addTitle(Component title) {
        currententrypanel = null;

        var titlepanel = new JPanel(new BorderLayout());
        titlepanel.add(title, BorderLayout.CENTER);
        titlepanel.applyComponentOrientation(getComponentOrientation());

        menucontainer.add(titlepanel);
    }

    public void addEntry(Component entry) {
        if (currententrypanel == null) {
            currententrypanel = new JPanel(new GridLayout(0, 6, 5, 5));
            currententrypanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 20, 0));
            menucontainer.add(currententrypanel);
        }

        currententrypanel.add(entry);
        currententrypanel.applyComponentOrientation(getComponentOrientation());
    }

    public JPanel getMenuContainer() {
        return menucontainer;
    }

    private void initComponents() {
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        setFont(new Font("Arial", Font.PLAIN, 14));
        setLayout(new BorderLayout());

        menucontainer = new JPanel();
        menucontainer.setFont(new Font("Arial", Font.PLAIN, 14));
        menucontainer.setLayout(new BoxLayout(menucontainer, BoxLayout.Y_AXIS));
        add(menucontainer, BorderLayout.NORTH);
    }
}
