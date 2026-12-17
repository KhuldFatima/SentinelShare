package com.sentinelshare.security;

import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.util.Base64;

@Service
public class CryptoService {

    private static final String AES_ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int KEY_SIZE_BITS = 256;
    private static final int IV_LENGTH_BYTES = 12; // 96-bit recommended for GCM
    private static final int TAG_LENGTH_BITS = 128;

    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * Generates a fresh 256-bit AES key (used as a per-file DEK or master KEK).
     */
    public SecretKey generateKey() throws Exception {
        KeyGenerator keyGen = KeyGenerator.getInstance(AES_ALGORITHM);
        keyGen.init(KEY_SIZE_BITS, secureRandom);
        return keyGen.generateKey();
    }

    /**
     * Encrypts plaintext bytes using AES-256-GCM.
     * Output format: [12-byte IV] + [ciphertext + 16-byte GCM auth tag]
     */
    public byte[] encrypt(byte[] plaintext, SecretKey key) throws Exception {
        byte[] iv = new byte[IV_LENGTH_BYTES];
        secureRandom.nextBytes(iv);

        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        GCMParameterSpec spec = new GCMParameterSpec(TAG_LENGTH_BITS, iv);
        cipher.init(Cipher.ENCRYPT_MODE, key, spec);

        byte[] ciphertext = cipher.doFinal(plaintext);

        // Prepend IV to ciphertext so decryption has everything it needs
        byte[] encryptedPayload = new byte[iv.length + ciphertext.length];
        System.arraycopy(iv, 0, encryptedPayload, 0, iv.length);
        System.arraycopy(ciphertext, 0, encryptedPayload, iv.length, ciphertext.length);

        return encryptedPayload;
    }

    /**
     * Decrypts an AES-256-GCM payload formatted as [12-byte IV] + [ciphertext + tag].
     * Throws AEADBadTagException if the file or tag was tampered with.
     */
    public byte[] decrypt(byte[] encryptedPayload, SecretKey key) throws Exception {
        byte[] iv = new byte[IV_LENGTH_BYTES];
        byte[] ciphertext = new byte[encryptedPayload.length - IV_LENGTH_BYTES];

        System.arraycopy(encryptedPayload, 0, iv, 0, iv.length);
        System.arraycopy(encryptedPayload, iv.length, ciphertext, 0, ciphertext.length);

        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        GCMParameterSpec spec = new GCMParameterSpec(TAG_LENGTH_BITS, iv);
        cipher.init(Cipher.DECRYPT_MODE, key, spec);

        return cipher.doFinal(ciphertext);
    }

    /**
     * Wraps (encrypts) a per-file DEK using the master KEK and returns Base64.
     */
    public String wrapKey(SecretKey fileKey, SecretKey masterKey) throws Exception {
        byte[] wrappedBytes = encrypt(fileKey.getEncoded(), masterKey);
        return Base64.getEncoder().encodeToString(wrappedBytes);
    }

    /**
     * Unwraps (decrypts) a Base64-encoded wrapped DEK using the master KEK.
     */
    public SecretKey unwrapKey(String wrappedKeyBase64, SecretKey masterKey) throws Exception {
        byte[] wrappedBytes = Base64.getDecoder().decode(wrappedKeyBase64);
        byte[] rawKeyBytes = decrypt(wrappedBytes, masterKey);
        return new SecretKeySpec(rawKeyBytes, AES_ALGORITHM);
    }
}