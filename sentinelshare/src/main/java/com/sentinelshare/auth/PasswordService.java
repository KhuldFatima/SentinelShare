package com.sentinelshare.auth;

import org.springframework.stereotype.Service;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

@Service
public class PasswordService {

    private static final int SALT_BYTES = 16;
    private static final int ITERATIONS = 210_000;
    private static final int HASH_BITS = 256;

    private final SecureRandom random = new SecureRandom();

    public String generateSalt() {
        byte[] salt = new byte[SALT_BYTES];
        random.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    /** PBKDF2 = salted SHA-256 repeated many times, which slows down guessing. */
    public String hashPassword(String rawPassword, String salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(rawPassword.toCharArray(),
                    Base64.getDecoder().decode(salt), ITERATIONS, HASH_BITS);
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(hash);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Password hashing failed", e);
        }
    }

    public boolean verifyPassword(String rawPassword, String storedSalt, String storedHash) {
        if (rawPassword == null) {
            return false;
        }
        // Constant-time comparison, so timing does not leak information
        return MessageDigest.isEqual(
                Base64.getDecoder().decode(hashPassword(rawPassword, storedSalt)),
                Base64.getDecoder().decode(storedHash));
    }
}