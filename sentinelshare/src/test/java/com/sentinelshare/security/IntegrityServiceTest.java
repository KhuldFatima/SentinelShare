package com.sentinelshare.security;

import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class IntegrityServiceTest {

    private final IntegrityService integrityService =
            new IntegrityService();

    @Test
    void testHashGeneration() throws Exception {

        byte[] data = "abc".getBytes(StandardCharsets.UTF_8);

        String hash = integrityService.computeSha256(data);

        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            hash
        );
    }

    @Test
    void testValidIntegrity() throws Exception {

        byte[] data = "Original File"
                .getBytes(StandardCharsets.UTF_8);

        String hash = integrityService.computeSha256(data);

        assertTrue(integrityService.verifySha256(data, hash));
    }

    @Test
    void testTamperedFile() throws Exception {

        byte[] original = "Original File"
                .getBytes(StandardCharsets.UTF_8);

        byte[] modified = "Modified File"
                .getBytes(StandardCharsets.UTF_8);

        String hash =
                integrityService.computeSha256(original);

        assertFalse(
                integrityService.verifySha256(modified, hash)
        );
    }

    @Test
    void testNullHash() throws Exception {

        assertFalse(
                integrityService.verifySha256(
                        new byte[]{1, 2, 3}, null
                )
        );
    }

    @Test
    void testEmptyFile() throws Exception {

        String hash =
                integrityService.computeSha256(new byte[0]);

        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            hash
        );
    }
}