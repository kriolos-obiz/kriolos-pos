/*
 * Copyright (C) 2026 KriolOS <https://github.com/kriolos>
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
package com.openbravo.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link AltEncrypter} verifying AES/GCM/NoPadding authenticated
 * encryption, unique IV/salt generation, tamper detection, and error handling (KP-257).
 */
@DisplayName("AltEncrypter AES/GCM Security Tests (KP-257)")
class AltEncrypterTest {

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        "secret",
        "P@ssw0rd!#2026",
        "SenhaComAcentos_SãoVicente_€$",
        "A very long database credential string spanning multiple AES-256-GCM blocks 0123456789ABCDEF"
    })
    @DisplayName("Round-trips UTF-8 plaintexts cleanly with v2: AES/GCM format")
    void encryptDecryptRoundTrip(String plaintext) {
        AltEncrypter encrypter = new AltEncrypter("cypherkeyadmin");

        String ciphertext = encrypter.encrypt(plaintext);
        assertNotNull(ciphertext);
        assertTrue(ciphertext.startsWith("v2:"), "Ciphertext must carry v2: version prefix");

        String decrypted = encrypter.decrypt(ciphertext);
        assertEquals(plaintext, decrypted);
    }

    @Test
    @DisplayName("Produces distinct ciphertexts for identical plaintext due to random salt and IV")
    void producesUniqueCiphertextPerEncryption() {
        AltEncrypter encrypter = new AltEncrypter("cypherkeypos");

        String first = encrypter.encrypt("same-password");
        String second = encrypter.encrypt("same-password");

        assertNotNull(first);
        assertNotNull(second);
        assertNotEquals(first, second, "Each encryption must use a fresh random salt and IV");
        assertEquals("same-password", encrypter.decrypt(first));
        assertEquals("same-password", encrypter.decrypt(second));
    }

    @Test
    @DisplayName("Rejects tampered ciphertext via GCM authentication tag verification")
    void rejectsTamperedCiphertext() {
        AltEncrypter encrypter = new AltEncrypter("cypherkeypos");
        String ciphertext = encrypter.encrypt("sensitive-secret");
        assertNotNull(ciphertext);

        // Flip the last hex character of the GCM tag
        char last = ciphertext.charAt(ciphertext.length() - 1);
        char flipped = (last == '0') ? '1' : '0';
        String tampered = ciphertext.substring(0, ciphertext.length() - 1) + flipped;

        assertNull(encrypter.decrypt(tampered), "Tampered GCM ciphertext must be rejected");
    }

    @Test
    @DisplayName("Rejects decryption with wrong passphrase")
    void rejectsWrongPassphrase() {
        AltEncrypter encrypterA = new AltEncrypter("cypherkeyuserA");
        AltEncrypter encrypterB = new AltEncrypter("cypherkeyuserB");

        String ciphertext = encrypterA.encrypt("my-db-password");
        assertNotNull(ciphertext);
        assertNull(encrypterB.decrypt(ciphertext), "Wrong passphrase must fail GCM authentication");
    }

    @Test
    @DisplayName("Handles null, malformed, and legacy non-v2 inputs safely without throwing")
    void handlesNullMalformedAndLegacyInputsSafely() {
        AltEncrypter encrypter = new AltEncrypter("cypherkeypos");

        assertNull(encrypter.encrypt(null));
        assertNull(encrypter.decrypt(null));
        assertNull(encrypter.decrypt(""));
        assertNull(encrypter.decrypt("DEADBEEF01234567")); // legacy non-v2 format
        assertNull(encrypter.decrypt("v2:001122")); // too short for salt+iv+tag
        assertNull(encrypter.decrypt("v2:ZZZZ_NOT_HEX")); // malformed hex
    }
}
