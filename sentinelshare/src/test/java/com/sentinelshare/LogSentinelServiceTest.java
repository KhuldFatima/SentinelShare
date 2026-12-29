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
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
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

        List<Object> alerts = logSentinelService.analyzeAlerts();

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

        List<Object> alerts = logSentinelService.analyzeAlerts();

        assertFalse(alerts.isEmpty(), "Expected off-hour access alert");
        @SuppressWarnings("unchecked")
        Map<String, Object> first = (Map<String, Object>) alerts.get(0);
        assertEquals("OFF_HOUR_ACCESS", first.get("rule"));
    }

    @Test
    void returnsNoAlertsForNormalActivity() {
        LocalDateTime noon = LocalDateTime.of(2026, 12, 29, 12, 0);
        List<AuditLog> logs = List.of(
                makeLog(1L, "FILE_DOWNLOADED", "ref-normal", noon)
        );
        when(auditLogRepository.findAllByOrderByTimestampAsc()).thenReturn(logs);

        List<Object> alerts = logSentinelService.analyzeAlerts();

        assertTrue(alerts.isEmpty(), "Expected no alerts for normal daytime download");
    }

    @Test
    void handlesDifferentTokenReferencesIndependently() {
        LocalDateTime noon = LocalDateTime.of(2026, 12, 29, 12, 0);
        List<AuditLog> logs = List.of(
                makeLog(1L, "ACCESS_DENIED", "ref-one", noon),
                makeLog(2L, "ACCESS_DENIED", "ref-one", noon.plusMinutes(1)),
                makeLog(3L, "ACCESS_DENIED", "ref-two", noon.plusMinutes(2)),
                makeLog(4L, "ACCESS_DENIED", "ref-two", noon.plusMinutes(3))
        );
        when(auditLogRepository.findAllByOrderByTimestampAsc()).thenReturn(logs);

        List<Object> alerts = logSentinelService.analyzeAlerts();

        assertTrue(alerts.isEmpty(), "Expected no repeated-failure alert below threshold per token");
    }

    @Test
    void handlesEmptyLogsAndNullFieldsSafely() {
        when(auditLogRepository.findAllByOrderByTimestampAsc()).thenReturn(List.of());
        assertTrue(logSentinelService.analyzeAlerts().isEmpty());

        AuditLog incomplete = new AuditLog(null, null, null, null);
        ReflectionTestUtils.setField(incomplete, "id", 10L);
        ReflectionTestUtils.setField(incomplete, "timestamp", null);
        when(auditLogRepository.findAllByOrderByTimestampAsc()).thenReturn(List.of(incomplete));

        assertTrue(logSentinelService.analyzeAlerts().isEmpty());
    }
}