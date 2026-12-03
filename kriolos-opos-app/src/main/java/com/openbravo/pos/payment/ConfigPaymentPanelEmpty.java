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

import com.openbravo.pos.config.AppConfig;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.GroupLayout;
import javax.swing.JPanel;

/**
 *
 * @author  Mikel Irurita
 */
public class ConfigPaymentPanelEmpty extends javax.swing.JPanel implements PaymentConfiguration {
    private static final long serialVersionUID = 1L;

    public ConfigPaymentPanelEmpty() {
        initComponents();
    }

    @Override
    public JPanel getComponent() {  
        return this;
    }

    @Override
    public void loadProperties(AppConfig config) {
        
    }

    @Override
    public void saveProperties(AppConfig config) {
        
    }
    
    private void initComponents() {
        setName("kriolos:payment:config-empty-panel");
        setBackground(new Color(255, 255, 255));
        setFont(new Font("Arial", Font.PLAIN, 14));
        setPreferredSize(new Dimension(650, 75));

        GroupLayout layout = new GroupLayout(this);
        setLayout(layout);
        layout.setHorizontalGroup(
                layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGap(0, 650, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
                layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGap(0, 150, Short.MAX_VALUE)
        );
    }

}
