package com.sentinelshare;

import com.sentinelshare.audit.AuditLogRepository;
import com.sentinelshare.links.FileRecord;
import com.sentinelshare.links.FileRecordRepository;
import com.sentinelshare.links.LinkService;
import com.sentinelshare.security.SecureWipeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;

@SpringBootTest
class CleanupFailureTest {

    @Autowired
    private LinkService linkService;

    @Autowired
    private FileRecordRepository repository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @MockitoBean
    private SecureWipeService wipeService;

    private boolean logged(String eventType) {
        return auditLogRepository.findAll().stream().anyMatch(l -> eventType.equals(l.getEventType()));
    }

    private FileRecord reload(FileRecord record) {
        return repository.findByClaimToken(record.getClaimToken()).orElseThrow();
    }

    @Test
    void failedDeletionIsRecordedAndRetried() throws Exception {
        doThrow(new IOException("locked")).when(wipeService).secureWipe(any());
        FileRecord record = linkService.create("a.txt", "a".getBytes(), null, 2, 2, 900L);

        assertFalse(linkService.destroy(record.getClaimToken(), 900L));
        assertTrue(reload(record).isWipePending());
        assertTrue(logged("CLEANUP_FAILED"));
        assertFalse(logged("FILE_DESTROYED"));
        assertThrows(ResponseStatusException.class,
                () -> linkService.download(record.getClaimToken(), null));

        doNothing().when(wipeService).secureWipe(any());
        linkService.cleanup();
        assertFalse(reload(record).isWipePending());
        assertTrue(logged("CLEANUP_COMPLETED"));
    }
}
