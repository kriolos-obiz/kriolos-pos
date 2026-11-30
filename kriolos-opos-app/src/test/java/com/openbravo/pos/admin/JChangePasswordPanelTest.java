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

package com.openbravo.pos.admin;

import com.openbravo.data.gui.modal.PosUIModal;
import com.openbravo.util.Hashcypher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.BorderLayout;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Headless unit tests for {@link JChangePasswordPanel}.
 * Validates programmatic layout initialization, Rule 7.2 URN anchoring, password hashing, and modal lifecycle.
 */
class JChangePasswordPanelTest {

    private JChangePasswordPanel panel;

    @BeforeEach
    void setUp() {
        panel = new JChangePasswordPanel();
    }

    @Test
    @DisplayName("Should initialize programmatic layout and anchor canonical Rule 7.2 URN identifiers")
    void shouldInitializeComponentsAndAnchorUrns() {
        assertInstanceOf(BorderLayout.class, panel.getLayout());
        assertEquals("kriolos:admin:change-password-panel", panel.getName());

        assertNotNull(panel.getTxtPasswordOld());
        assertEquals("kriolos:admin:txt-password-old", panel.getTxtPasswordOld().getName());

        assertNotNull(panel.getTxtPasswordNew());
        assertEquals("kriolos:admin:txt-password-new", panel.getTxtPasswordNew().getName());

        assertNotNull(panel.getTxtPasswordRepeat());
        assertEquals("kriolos:admin:txt-password-repeat", panel.getTxtPasswordRepeat().getName());

        assertNotNull(panel.getBtnOK());
        assertEquals("kriolos:admin:btn-ok", panel.getBtnOK().getName());

        assertNotNull(panel.getBtnCancel());
        assertEquals("kriolos:admin:btn-cancel", panel.getBtnCancel().getName());
    }

    @Test
    @DisplayName("Should clear new password and close modal on cancel button action")
    void shouldClearPasswordAndCloseModalOnCancel() {
        PosUIModal modalContext = mock(PosUIModal.class);
        panel.init(Hashcypher.hashString("oldpass"));
        panel.setModalContext(modalContext);

        panel.getBtnCancel().doClick();

        assertNull(panel.getNewPassword());
        verify(modalContext, times(1)).close();
    }

    @Test
    @DisplayName("Should hash new password, set modal result, and close modal when old password matches and new passwords match")
    void shouldUpdatePasswordAndCloseModalOnValidOk() {
        String oldHashed = Hashcypher.hashString("secret1");
        PosUIModal modalContext = mock(PosUIModal.class);

        panel.init(oldHashed);
        panel.setModalContext(modalContext);

        panel.getTxtPasswordOld().setText("secret1");
        panel.getTxtPasswordNew().setText("secret2");
        panel.getTxtPasswordRepeat().setText("secret2");

        panel.getBtnOK().doClick();

        String newHashed = panel.getNewPassword();
        assertNotNull(newHashed);
        assertTrue(Hashcypher.authenticate("secret2", newHashed));
        verify(modalContext, times(1)).setResult(newHashed);
        verify(modalContext, times(1)).close();
    }
}
