/*
 * Copyright (C) 2022 Paulo Borges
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
package com.openbravo.pos.domain.navigation;


/**
 *
 * @author poolb
 */
public interface Menu {
    MenuGroup addGroup(String key);

    interface MenuGroup {
        void addPanel(String icon, String key, String classname);
        void addExecution(String icon, String key, String classname);
        Submenu addSubmenu(String icon, String key, String classname);
        void addChangePasswordAction();
        void addExitAction();
    }

    interface Submenu {
        void addTitle(String key);
        void addPanel(String icon, String key, String classname);
        void addExecution(String icon, String key, String classname);
        Submenu addSubmenu(String icon, String key, String classname);
    }
}
