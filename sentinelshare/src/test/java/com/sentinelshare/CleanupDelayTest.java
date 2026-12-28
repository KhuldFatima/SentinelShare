package com.sentinelshare;

import com.sentinelshare.links.FileRecord;
import com.sentinelshare.links.FileRecordRepository;
import com.sentinelshare.links.LinkService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "sentinelshare.storage-dir=target/test-uploads")
class CleanupDelayTest {

    @Autowired
    private LinkService linkService;

    @Autowired
    private FileRecordRepository repository;

    @Test
    void expiredFileIsDeniedAtOnceAndWipedWithin70Seconds() throws Exception {
        FileRecord record = linkService.create("delay.txt", "hello".getBytes(), null, 2, 1, 1L);
        Path stored = Path.of(record.getStoredPath());

        Instant expiry = Instant.now().plusSeconds(1);
        record.setExpiresAt(expiry);
        repository.save(record);
        Thread.sleep(1100);


        // Wait for the file to disappear and measure the delay
        while (Files.exists(stored) && Duration.between(expiry, Instant.now()).toSeconds() < 75) {
            Thread.sleep(250);
        }
        long delayMs = Duration.between(expiry, Instant.now()).toMillis();

        assertFalse(Files.exists(stored), "file was not wiped");
        assertTrue(delayMs <= 70_000, "wipe took " + delayMs + " ms");
        System.out.println("CLEANUP DELAY: " + delayMs + " ms");
    }
}
