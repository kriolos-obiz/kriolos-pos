/*
 * Copyright (C) 2022-2026 KriolOS <https://github.com/kriolos>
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

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Authenticated symmetric encrypter using {@code AES/GCM/NoPadding} with
 * 256-bit {@code PBKDF2WithHmacSHA256} key derivation, random 16-byte salt,
 * random 12-byte IV/nonce, and 128-bit GCM authentication tag.
 *
 * <p>Ciphertexts are encoded as {@code v2:<hex(salt || iv || ciphertext+tag)>}.
 * Instances are thread-safe because a fresh {@link Cipher} is created per operation.</p>
 *
 * @author KriolOS POS
 */
public class AltEncrypter {

    private static final Logger LOGGER = Logger.getLogger(AltEncrypter.class.getName());

    private static final String CIPHER_TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String KEY_ALGORITHM = "AES";
    private static final String KDF_ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final String VERSION_PREFIX = "v2:";

    private static final int PBKDF2_ITERATIONS = 65_536;
    private static final int KEY_LENGTH_BITS = 256;
    private static final int SALT_LENGTH_BYTES = 16;
    private static final int IV_LENGTH_BYTES = 12;
    private static final int GCM_TAG_LENGTH_BITS = 128;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final char[] passPhrase;

    public AltEncrypter(String passPhrase) {
        this.passPhrase = (passPhrase != null ? passPhrase : "").toCharArray();
    }

    /**
     * Encrypts the given UTF-8 plaintext with a fresh random salt and 96-bit IV.
     *
     * @param str plaintext to encrypt
     * @return versioned hex ciphertext prefixed with {@code v2:}, or {@code null} on error
     */
    public String encrypt(String str) {
        if (str == null) {
            return null;
        }
        try {
            byte[] salt = new byte[SALT_LENGTH_BYTES];
            byte[] iv = new byte[IV_LENGTH_BYTES];
            SECURE_RANDOM.nextBytes(salt);
            SECURE_RANDOM.nextBytes(iv);

            SecretKey key = deriveKey(salt);
            Cipher cipher = Cipher.getInstance(CIPHER_TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            byte[] encrypted = cipher.doFinal(str.getBytes(StandardCharsets.UTF_8));

            ByteBuffer buffer = ByteBuffer.allocate(salt.length + iv.length + encrypted.length);
            buffer.put(salt);
            buffer.put(iv);
            buffer.put(encrypted);

            return VERSION_PREFIX + StringUtils.byte2hex(buffer.array());
        } catch (GeneralSecurityException e) {
            LOGGER.log(Level.WARNING, "Failed to encrypt value with AES/GCM", e);
            return null;
        }
    }

    /**
     * Decrypts a {@code v2:} AES/GCM ciphertext produced by {@link #encrypt(String)}.
     *
     * @param str versioned ciphertext
     * @return decrypted UTF-8 plaintext, or {@code null} if invalid, tampered, or legacy format
     */
    public String decrypt(String str) {
        if (str == null || !str.startsWith(VERSION_PREFIX)) {
            if (str != null && !str.isEmpty()) {
                LOGGER.log(Level.WARNING, "Unsupported legacy encrypted credential format; please re-save password in Configuration");
            }
            return null;
        }
        try {
            byte[] payload = StringUtils.hex2byte(str.substring(VERSION_PREFIX.length()));
            int minLength = SALT_LENGTH_BYTES + IV_LENGTH_BYTES + (GCM_TAG_LENGTH_BITS / 8);
            if (payload.length < minLength) {
                return null;
            }

            ByteBuffer buffer = ByteBuffer.wrap(payload);
            byte[] salt = new byte[SALT_LENGTH_BYTES];
            byte[] iv = new byte[IV_LENGTH_BYTES];
            byte[] encrypted = new byte[buffer.remaining() - SALT_LENGTH_BYTES - IV_LENGTH_BYTES];
            buffer.get(salt);
            buffer.get(iv);
            buffer.get(encrypted);

            SecretKey key = deriveKey(salt);
            Cipher cipher = Cipher.getInstance(CIPHER_TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            byte[] decrypted = cipher.doFinal(encrypted);

            return new String(decrypted, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            LOGGER.log(Level.FINE, "Failed to decrypt AES/GCM payload", e);
            return null;
        }
    }

    private SecretKey deriveKey(byte[] salt) throws GeneralSecurityException {
        SecretKeyFactory factory = SecretKeyFactory.getInstance(KDF_ALGORITHM);
        KeySpec spec = new PBEKeySpec(passPhrase, salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS);
        byte[] keyBytes = factory.generateSecret(spec).getEncoded();
        return new SecretKeySpec(keyBytes, KEY_ALGORITHM);
    }
}
