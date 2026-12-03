/*
 * Copyright (C) 2026 KriolOS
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
package com.openbravo.pos.forms;

import com.openbravo.pos.config.AppConfig;
import com.openbravo.pos.spi.config.BootstrapConfig;
import com.openbravo.pos.ui.api.POSThemeManager;

/**
 *
 * @author dev
 */
public class SystemSettings {


    public static void applySystemProperties(BootstrapConfig config) {
        // Set the look and feel.
        String newThemeProperty = config.getUiTheme();
        applyPosTheme(newThemeProperty);
    }

    public static void applySystemProperties(AppConfig config) {
        applySystemProperties((BootstrapConfig) config);
    }

    public static void applyPosTheme(String themeId) {
        POSThemeManager.applyTheme(themeId);
    }
}
