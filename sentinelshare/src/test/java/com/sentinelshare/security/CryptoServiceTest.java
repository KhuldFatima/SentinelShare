package com.sentinelshare.security;

import org.junit.jupiter.api.Test;
import javax.crypto.SecretKey;
import javax.crypto.AEADBadTagException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class CryptoServiceTest {

    private final CryptoService cryptoService =
            new CryptoService();

    @Test
    void testKeyGeneration() throws Exception {

        SecretKey key = cryptoService.generateKey();

        assertNotNull(key);
        assertEquals("AES", key.getAlgorithm());
        assertEquals(32, key.getEncoded().length);
    }

    @Test
    void testEncryptionDecryption() throws Exception {

        SecretKey key = cryptoService.generateKey();

        byte[] original =
                "SentinelShare Confidential File"
                .getBytes(StandardCharsets.UTF_8);

        byte[] encrypted =
                cryptoService.encrypt(original, key);

        byte[] decrypted =
                cryptoService.decrypt(encrypted, key);

        assertFalse(Arrays.equals(original, encrypted));
        assertArrayEquals(original, decrypted);
    }

    @Test
    void testRandomEncryption() throws Exception {

        SecretKey key = cryptoService.generateKey();

        byte[] data = "Secret Data"
                .getBytes(StandardCharsets.UTF_8);

        byte[] encrypted1 =
                cryptoService.encrypt(data, key);

        byte[] encrypted2 =
                cryptoService.encrypt(data, key);

        assertFalse(Arrays.equals(encrypted1, encrypted2));
    }

    @Test
    void testWrongKeyDecryption() throws Exception {

        SecretKey correctKey = cryptoService.generateKey();
        SecretKey wrongKey = cryptoService.generateKey();

        byte[] data = "Protected File"
                .getBytes(StandardCharsets.UTF_8);

        byte[] encrypted =
                cryptoService.encrypt(data, correctKey);

        assertThrows(AEADBadTagException.class, () ->
                cryptoService.decrypt(encrypted, wrongKey));
    }

    @Test
    void testKeyWrappingAndUnwrapping() throws Exception {

        SecretKey fileKey = cryptoService.generateKey();
        SecretKey masterKey = cryptoService.generateKey();

        String wrappedKey =
                cryptoService.wrapKey(fileKey, masterKey);

        SecretKey recoveredKey =
                cryptoService.unwrapKey(wrappedKey, masterKey);

        assertArrayEquals(
                fileKey.getEncoded(),
                recoveredKey.getEncoded()
        );
    }

    @Test
    void testTamperDetection() throws Exception {

        SecretKey key = cryptoService.generateKey();

        byte[] data = "Original Content"
                .getBytes(StandardCharsets.UTF_8);

        byte[] encrypted =
                cryptoService.encrypt(data, key);

        encrypted[encrypted.length - 1] ^= 1;

        assertThrows(AEADBadTagException.class, () ->
                cryptoService.decrypt(encrypted, key));
    }
}