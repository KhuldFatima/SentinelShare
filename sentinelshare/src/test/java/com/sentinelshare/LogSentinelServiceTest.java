package com.sentinelshare;

import com.sentinelshare.audit.AuditLog;
import com.sentinelshare.audit.AuditLogRepository;
import com.sentinelshare.audit.LogSentinelService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LogSentinelServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private LogSentinelService logSentinelService;

    private AuditLog makeLog(Long id, String eventType, String tokenRef, LocalDateTime dateTime) {
        AuditLog log = new AuditLog(tokenRef, eventType, "test-actor", "Test event");
        ReflectionTestUtils.setField(log, "id", id);
        ReflectionTestUtils.setField(log, "timestamp", dateTime);
        return log;
    }

    @Test
    void detectsRepeatedFailedAccessAndSuccessAfterFailure() {
        LocalDateTime noon = LocalDateTime.of(2026, 12, 29, 12, 0);
        List<AuditLog> logs = List.of(
                makeLog(1L, "ACCESS_DENIED", "ref-abc", noon),
                makeLog(2L, "ACCESS_DENIED", "ref-abc", noon.plusMinutes(1)),
                makeLog(3L, "ACCESS_DENIED", "ref-abc", noon.plusMinutes(2)),
                makeLog(4L, "FILE_DOWNLOADED", "ref-abc", noon.plusMinutes(3))
        );
        when(auditLogRepository.findAllByOrderByTimestampAsc()).thenReturn(logs);

        var alerts = logSentinelService.analyzeAlerts();

        assertFalse(alerts.isEmpty(), "Expected anomaly alerts to be generated");
        assertTrue(alerts.size() >= 2, "Expected both repeated failure and success-after-failure alerts");
    }

    @Test
    void detectsOffHourAccess() {
        LocalDateTime lateNight = LocalDateTime.of(2026, 12, 29, 23, 30);
        List<AuditLog> logs = List.of(
                makeLog(1L, "FILE_DOWNLOADED", "ref-night", lateNight)
        );
        when(auditLogRepository.findAllByOrderByTimestampAsc()).thenReturn(logs);

        var alerts = logSentinelService.analyzeAlerts();

        assertFalse(alerts.isEmpty(), "Expected off-hour access alert");
    }

    @Test
    void returnsNoAlertsForNormalActivity() {
        LocalDateTime noon = LocalDateTime.of(2026, 12, 29, 12, 0);
        List<AuditLog> logs = List.of(
                makeLog(1L, "FILE_DOWNLOADED", "ref-normal", noon)
        );
        when(auditLogRepository.findAllByOrderByTimestampAsc()).thenReturn(logs);

        var alerts = logSentinelService.analyzeAlerts();

        assertTrue(alerts.isEmpty(), "Expected no alerts for normal daytime download");
    }
}