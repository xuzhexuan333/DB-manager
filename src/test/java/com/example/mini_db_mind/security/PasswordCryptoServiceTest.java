package com.example.mini_db_mind.security;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class PasswordCryptoServiceTest {

    private static final String TEST_KEY =
            Base64.getEncoder().encodeToString(new byte[32]);

    private final PasswordCryptoService cryptoService =
            new PasswordCryptoService(TEST_KEY);

    @Test
    void shouldEncryptAndDecrypt() {
        String plainText = "root123456";

        String cipherText = cryptoService.encrypt(plainText);

        assertNotEquals(plainText, cipherText);
        assertTrue(cipherText.startsWith("v1:"));
        assertEquals(plainText, cryptoService.decrypt(cipherText));
    }

    @Test
    void shouldGenerateDifferentCipherTextForSamePassword() {
        String cipherText1 = cryptoService.encrypt("root123456");
        String cipherText2 = cryptoService.encrypt("root123456");

        assertNotEquals(cipherText1, cipherText2);
        assertEquals("root123456", cryptoService.decrypt(cipherText1));
        assertEquals("root123456", cryptoService.decrypt(cipherText2));
    }

    @Test
    void shouldFailWhenCipherTextIsTampered() {
        String cipherText = cryptoService.encrypt("root123456");
        String[] parts = cipherText.split(":", -1);

        byte[] data = Base64.getDecoder().decode(parts[2]);
        data[0] = (byte) (data[0] ^ 0x01);

        String tampered = parts[0]
                + ":" + parts[1]
                + ":" + Base64.getEncoder().encodeToString(data);

        assertThrows(
                IllegalStateException.class,
                () -> cryptoService.decrypt(tampered));
    }

    @Test
    void shouldFailWhenDecryptWithWrongKey() {
        String cipherText = cryptoService.encrypt("root123456");

        byte[] otherKeyBytes = new byte[32];
        Arrays.fill(otherKeyBytes, (byte) 1);
        String otherKey = Base64.getEncoder().encodeToString(otherKeyBytes);

        PasswordCryptoService otherService =
                new PasswordCryptoService(otherKey);

        assertThrows(
                IllegalStateException.class,
                () -> otherService.decrypt(cipherText));
    }

    @Test
    void shouldFailWhenKeyLengthIsInvalid() {
        String shortKey = Base64.getEncoder().encodeToString(new byte[16]);

        assertThrows(
                IllegalStateException.class,
                () -> new PasswordCryptoService(shortKey));
    }
}
