package com.sentinelshare.security;

import org.springframework.stereotype.Service;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class SecureWipeService {

    /**
     * Overwrites a file's bytes with zeros before deleting it from disk
     * so deleted encrypted archives cannot be easily recovered.
     */
    public void secureWipe(Path filePath) throws IOException {
        if (filePath == null || !Files.exists(filePath)) {
            return;
        }

        long length = Files.size(filePath);
        try (RandomAccessFile raf = new RandomAccessFile(filePath.toFile(), "rws")) {
            raf.seek(0);
            byte[] zeros = new byte[4096];
            long remaining = length;
            while (remaining > 0) {
                int toWrite = (int) Math.min(zeros.length, remaining);
                raf.write(zeros, 0, toWrite);
                remaining -= toWrite;
            }
        }
        Files.deleteIfExists(filePath);
    }
}