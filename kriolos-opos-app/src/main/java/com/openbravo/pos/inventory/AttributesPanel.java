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

import com.openbravo.data.loader.Datas;
import com.openbravo.data.model.*;
import com.openbravo.data.user.EditorRecord;
import com.openbravo.format.Formats;
import com.openbravo.basic.AppLocal;
import com.openbravo.pos.panels.JPanelTable2;

/**
 *
 * @author adrian
 */
@SuppressWarnings("rawtypes")
public class AttributesPanel extends JPanelTable2 {
    private static final long serialVersionUID = 1L;
    
    private EditorRecord editor;

    /** Creates a new instance of JPanelCategories */
    public AttributesPanel() {        
    }

    /**
     *
     */
    @Override
    protected void init() {          
        
        row = new Row(
                new Field("ID", Datas.STRING, Formats.STRING),
                new Field(AppLocal.getIntString("label.name"), Datas.STRING, Formats.STRING, true, true, true)
        );
        
        Table table = new Table(
                "attribute",
                new PrimaryKey("ID"),
                new Column("NAME"));
        
        lpr = row.getListProvider(app.getSession(), table);
        spr = row.getSaveProvider(app.getSession(), table);        
        
        editor = new AttributesEditor(dirty);    
    }

    /**
     *
     * @return
     */
    @Override
    public EditorRecord<?> getEditor() {
        return editor;
    }

    /**
     *
     * @return
     */
    @Override
    public String getTitle() {
        return AppLocal.getIntString("Menu.Attributes");
    }        
}
