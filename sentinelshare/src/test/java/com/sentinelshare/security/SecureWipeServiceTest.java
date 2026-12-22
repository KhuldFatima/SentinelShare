package com.sentinelshare.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SecureWipeServiceTest {

    private final SecureWipeService wipeService =
            new SecureWipeService();

    @TempDir
    Path tempDir;

    @Test
    void testFileDeletion() throws Exception {

        Path file = tempDir.resolve("test.txt");

        Files.writeString(file, "Confidential Data");

        wipeService.secureWipe(file);

        assertFalse(Files.exists(file));
    }

    @Test
    void testEmptyFileDeletion() throws Exception {

        Path file = tempDir.resolve("empty.txt");

        Files.createFile(file);

        wipeService.secureWipe(file);

        assertFalse(Files.exists(file));
    }

    @Test
    void testLargeFileDeletion() throws Exception {

        Path file = tempDir.resolve("large.bin");

        Files.write(file, new byte[10000]);

        wipeService.secureWipe(file);

        assertFalse(Files.exists(file));
    }

    @Test
    void testMissingFile() {

        Path file = tempDir.resolve("missing.txt");

        assertDoesNotThrow(() ->
                wipeService.secureWipe(file)
        );
    }

    @Test
    void testNullPath() {

        assertDoesNotThrow(() ->
                wipeService.secureWipe(null)
        );
    }
}