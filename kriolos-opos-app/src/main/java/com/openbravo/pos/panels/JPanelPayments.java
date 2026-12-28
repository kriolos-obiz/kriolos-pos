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

package com.openbravo.pos.panels;

import com.openbravo.data.user.EditorRecord;
import com.openbravo.data.user.ListProvider;
import com.openbravo.data.user.SaveProvider;
import com.openbravo.basic.AppLocal;
import com.openbravo.pos.payment.DataLogicPayments;
import com.openbravo.pos.payment.PaymentMovement;
import com.openbravo.pos.payment.TreasuryService;

/**
 * Cash drawer payments panel for managing cash-in and cash-out operations.
 *
 * @author adrianromero
 * @author KriolOS
 */
public class JPanelPayments extends JPanelTable {
    private static final long serialVersionUID = 1L;
    
    private PaymentsEditor jeditor;    
    private TreasuryService treasuryService = null;
    
    /** Creates a new instance of JPanelPayments */
    public JPanelPayments() {
    }
    
    /**
     *
     */
    @Override
    protected void init() {
        treasuryService = app.getBean(TreasuryService.class);
        if (treasuryService == null) {
            treasuryService = app.getBean(DataLogicPayments.class);
        }
        jeditor = new PaymentsEditor(app, dirty);    
    }
    
    /**
     *
     * @return
     */
    @Override
    public ListProvider<PaymentMovement> getListProvider() {
        return null;
    }
    
    /**
     *
     * @return
     */
    @Override
    public SaveProvider<PaymentMovement> getSaveProvider() {
        return treasuryService != null ? treasuryService.getPaymentMovementSaveProvider() : null;
    }
    
    /**
     *
     * @return
     */
    @Override
    public EditorRecord<PaymentMovement> getEditor() {
        return jeditor;
    }
    
    /**
     *
     * @return
     */
    @Override
    public String getTitle() {
        return AppLocal.getIntString("Menu.Payments");
    }    
}
