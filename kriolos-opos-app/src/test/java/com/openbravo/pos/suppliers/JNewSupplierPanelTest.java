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

import com.openbravo.basic.BasicException;
import com.openbravo.data.gui.modal.PosUIModal;
import com.openbravo.data.loader.SentenceExec;
import com.openbravo.data.loader.TableDefinition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.BorderLayout;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Headless unit tests for {@link JNewSupplierPanel}.
 * Validates programmatic Swing layout initialization, Rule 7.2 URN anchoring, and modal lifecycle.
 */
class JNewSupplierPanelTest {

    private JNewSupplierPanel panel;

    @BeforeEach
    void setUp() {
        panel = new JNewSupplierPanel();
    }

    @Test
    @DisplayName("Should initialize programmatic layout and anchor canonical Rule 7.2 URN identifiers")
    void shouldInitializeComponentsAndAnchorUrns() {
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals("kriolos:suppliers:new-supplier-panel", panel.getName());

        assertNotNull(panel.getFormPanel());
        assertEquals("kriolos:suppliers:new-supplier-form-container", panel.getFormPanel().getName());
        assertInstanceOf(BorderLayout.class, panel.getFormPanel().getLayout());

        assertNotNull(panel.getBtnOK());
        assertEquals("kriolos:suppliers:btn-ok", panel.getBtnOK().getName());
        assertTrue(panel.getBtnOK().isEnabled());

        assertNotNull(panel.getBtnCancel());
        assertEquals("kriolos:suppliers:btn-cancel", panel.getBtnCancel().getName());
    }

    @Test
    @DisplayName("Should return null from createValue when SuppliersView is not initialized")
    void shouldReturnNullCreateValueWithoutView() throws BasicException {
        assertNull(panel.createValue());
        assertNull(panel.getSelectedSupplier());
    }

    @Test
    @DisplayName("Should clear selection and close modal on cancel button action")
    void shouldClearSelectionAndCloseModalOnCancel() {
        PosUIModal modalContext = mock(PosUIModal.class);
        panel.setModalContext(modalContext);

        panel.getBtnCancel().doClick();

        assertNull(panel.getSelectedSupplier());
        verify(modalContext, times(1)).close();
    }

    @Test
    @DisplayName("Should insert supplier, set modal result, and close modal on OK button action")
    @SuppressWarnings("unchecked")
    void shouldSaveSupplierAndCloseModalOnOk() throws BasicException {
        SupplierInfoExt draft = new SupplierInfoExt("sup-123");
        SupplierInfoExt saved = new SupplierInfoExt("sup-123");

        SuppliersView suppliersView = mock(SuppliersView.class);
        when(suppliersView.createValue()).thenReturn(draft);

        SentenceExec insertSentence = mock(SentenceExec.class);
        when(insertSentence.exec(draft)).thenReturn(1);

        TableDefinition<SupplierInfo> tableSuppliers = mock(TableDefinition.class);
        when(tableSuppliers.getInsertSentence()).thenReturn(insertSentence);

        SupplierService supplierService = mock(SupplierService.class);
        when(supplierService.getTableSuppliers()).thenReturn(tableSuppliers);
        when(supplierService.loadSupplierExt("sup-123")).thenReturn(saved);

        PosUIModal modalContext = mock(PosUIModal.class);

        panel.setSuppliersView(suppliersView);
        panel.setSupplierService(supplierService);
        panel.setModalContext(modalContext);

        panel.getBtnOK().doClick();

        assertSame(saved, panel.getSelectedSupplier());
        verify(insertSentence, times(1)).exec(draft);
        verify(modalContext, times(1)).setResult(saved);
        verify(modalContext, times(1)).close();
    }
}
