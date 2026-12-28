package com.sentinelshare;

import com.sentinelshare.links.FileRecord;
import com.sentinelshare.links.FileRecordRepository;
import com.sentinelshare.links.LinkService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "sentinelshare.storage-dir=target/test-uploads")
class LinkLifecycleTest {

    @Autowired
    private LinkService linkService;

    @Autowired
    private FileRecordRepository repository;

    private FileRecord newLink(String password) throws Exception {
        return linkService.create("test.txt", "hello".getBytes(), password, 2, 1, 1L);
    }

    private FileRecord reload(FileRecord record) {
        return repository.findByClaimToken(record.getClaimToken()).orElseThrow();
    }

    private void assertRefused(HttpStatus expected, FileRecord record, String password) {
        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> linkService.download(record.getClaimToken(), password));
        assertEquals(expected, e.getStatusCode());
    }

    @Test
    void wrongPasswordIsRefusedAndNotCounted() throws Exception {
        FileRecord record = newLink("secret123");
        assertRefused(HttpStatus.UNAUTHORIZED, record, "wrong");
        assertEquals(0, reload(record).getDownloadCount());
    }

    @Test
    void expiredLinkIsRefusedImmediately() throws Exception {
        FileRecord record = newLink(null);
        record.setExpiresAt(Instant.now().minusSeconds(1));
        repository.save(record);
        assertRefused(HttpStatus.GONE, record, null);
    }

    @Test
    void revokedLinkIsRefused() throws Exception {
        FileRecord record = newLink(null);
        linkService.destroy(record.getClaimToken(), 1L);
        assertRefused(HttpStatus.GONE, record, null);
        assertEquals(FileRecord.Status.DESTROYED, reload(record).getStatus());
    }

    @Test
    void anotherUserCannotRevoke() throws Exception {
        FileRecord record = newLink(null);
        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> linkService.destroy(record.getClaimToken(), 2L));
        assertEquals(HttpStatus.FORBIDDEN, e.getStatusCode());
    }

    @Test
    void twoRequestsCannotShareTheLastDownload() throws Exception {
        FileRecord record = newLink(null);
        Callable<Boolean> attempt = () -> {
            try {
                linkService.download(record.getClaimToken(), null);
                return true;
            } catch (ResponseStatusException e) {
                return false;
            }
        };
        var pool = Executors.newFixedThreadPool(2);
        try {
            long successes = 0;
            for (var result : pool.invokeAll(List.of(attempt, attempt))) {
                if (result.get()) successes++;
            }
            assertEquals(1, successes);
        } finally {
            pool.shutdown();
        }
        assertEquals(1, reload(record).getDownloadCount());
    }
}
