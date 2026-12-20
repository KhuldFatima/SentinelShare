package com.sentinelshare.security;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Service
public class IntegrityService {

    private static final String HASH_ALGORITHM = "SHA-256";

    /**
     * Computes the lowercase hex SHA-256 hash of a byte array.
     */
    public String computeSha256(byte[] data) throws Exception {
        MessageDigest digest = MessageDigest.getInstance(HASH_ALGORITHM);
        byte[] hashBytes = digest.digest(data);
        return HexFormat.of().formatHex(hashBytes);
    }

    /**
     * Verifies that the computed SHA-256 hash matches the expected hash
     * using constant-time comparison.
     */
    public boolean verifySha256(byte[] data, String expectedHexHash) throws Exception {
        if (expectedHexHash == null || expectedHexHash.isBlank()) {
            return false;
        }
        String actualHexHash = computeSha256(data);
        return MessageDigest.isEqual(
                actualHexHash.toLowerCase().getBytes(StandardCharsets.UTF_8),
                expectedHexHash.toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }
}