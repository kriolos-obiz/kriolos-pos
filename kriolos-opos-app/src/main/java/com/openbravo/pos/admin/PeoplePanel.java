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

package com.openbravo.pos.admin;

import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.ListCellRendererBasic;
import com.openbravo.data.loader.ComparatorCreator;
import com.openbravo.data.loader.TableDefinition;
import com.openbravo.data.loader.Vectorer;
import com.openbravo.data.user.EditorRecord;
import com.openbravo.data.user.ListProvider;
import com.openbravo.data.user.ListProviderCreator;
import com.openbravo.data.user.SaveProvider;
import com.openbravo.basic.AppLocal;
import com.openbravo.pos.panels.JPanelTable;
import javax.swing.ListCellRenderer;

/**
 *
 * @author adrianromero
 */
public class PeoplePanel extends JPanelTable {

    private static final long serialVersionUID = 1L;

    private PeopleService peopleService;
    private TableDefinition<PeopleInfo> tpeople;
    private PeopleView jeditor;
    
    /** Creates a new instance of JPanelPeople */
    public PeoplePanel() {
    }
    
    /**
     *
     */
    @Override
    protected void init() {      
        peopleService = app.getBean(PeopleService.class);        
        tpeople = peopleService.getTablePeople();           
        jeditor = new PeopleView(peopleService, dirty);    
    }
    
    /**
     *
     * @return
     */
    @Override
    public ListProvider<PeopleInfo> getListProvider() {
        return new ListProviderCreator<>(tpeople);
    }
    
    /**
     *
     * @return
     */
    @Override
    public SaveProvider<PeopleInfo> getSaveProvider() {
        return peopleService.getPeopleSaveProvider();
    }
    
    /**
     *
     * @return
     */
    @Override
    public Vectorer<PeopleInfo> getVectorer() {
        return new Vectorer<>() {
            @Override
            public String[] getHeaders() throws BasicException {
                return new String[]{AppLocal.getIntString("label.peoplename")};
            }

            @Override
            public String[] getValues(PeopleInfo p) throws BasicException {
                return new String[]{p != null && p.getName() != null ? p.getName() : ""};
            }
        };
    }
    
    /**
     *
     * @return
     */
    @Override
    public ComparatorCreator<?> getComparatorCreator() {
        return tpeople.getComparatorCreator(new int[] {1, 3});
    }
    
    /**
     *
     * @return
     */
    @Override
    public ListCellRenderer<?> getListCellRenderer() {
        return new ListCellRendererBasic(v -> v instanceof PeopleInfo p ? p.getName() : (v != null ? v.toString() : ""));
    }
    
    /**
     *
     * @return
     */
    @Override
    public EditorRecord<PeopleInfo> getEditor() {
        return jeditor;
    }
    
    /**
     *
     * @throws BasicException
     */
    @Override
    public void activate() throws BasicException {
        jeditor.activate();   
        super.activate();
    }      

    /**
     *
     * @return
     */
    @Override
    public String getTitle() {
        return AppLocal.getIntString("Menu.Users");
    }     
}
