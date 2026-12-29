package com.sentinelshare.audit;

import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class LogSentinelService {

    public static final LocalTime STANDARD_HOURS_START = LocalTime.of(8, 0);
    public static final LocalTime STANDARD_HOURS_END = LocalTime.of(20, 0);
    public static final int REPEATED_FAILURE_THRESHOLD = 3;

    private final AuditLogRepository auditLogRepository;

    public LogSentinelService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public List<Object> analyzeAlerts() {
        List<AuditLog> rawLogs = auditLogRepository.findAllByOrderByTimestampAsc();
        if (rawLogs == null || rawLogs.isEmpty()) {
            return new ArrayList<>();
        }

        List<AuditLog> logs = new ArrayList<>();
        for (AuditLog log : rawLogs) {
            if (log != null) {
                logs.add(log);
            }
        }
        logs.sort(Comparator.comparing(
                AuditLog::getTimestamp,
                Comparator.nullsLast(Comparator.naturalOrder())
        ));

        List<Object> alerts = new ArrayList<>();
        Map<String, Integer> failedCountsByToken = new HashMap<>();
        Set<String> tokensWithFailure = new HashSet<>();

        for (AuditLog log : logs) {
            String token = (log.getTokenRef() == null || log.getTokenRef().isBlank())
                    ? "UNKNOWN"
                    : log.getTokenRef().trim();
            String type = log.getEventType() == null ? "" : log.getEventType().trim();
            LocalDateTime timestamp = log.getTimestamp();
            String timestampText = timestamp == null ? "" : timestamp.toString();

            if (timestamp != null) {
                LocalTime time = timestamp.toLocalTime();
                if (time.isBefore(STANDARD_HOURS_START) || time.isAfter(STANDARD_HOURS_END)) {
                    if ("FILE_DOWNLOADED".equalsIgnoreCase(type) || "ACCESS_DENIED".equalsIgnoreCase(type)) {
                        alerts.add(createAlert(
                                "OFF_HOUR_ACCESS",
                                "MEDIUM",
                                token,
                                timestampText,
                                "Event " + type + " occurred outside standard hours (08:00-20:00)."
                        ));
                    }
                }
            }

            if ("ACCESS_DENIED".equalsIgnoreCase(type) || "INTEGRITY_FAILED".equalsIgnoreCase(type)) {
                tokensWithFailure.add(token);
                int count = failedCountsByToken.merge(token, 1, Integer::sum);
                if (count >= REPEATED_FAILURE_THRESHOLD) {
                    alerts.add(createAlert(
                            "REPEATED_FAILED_ACCESS",
                            "HIGH",
                            token,
                            timestampText,
                            "Token has " + count + " failed access/integrity events recorded."
                    ));
                }
            }

            if ("FILE_DOWNLOADED".equalsIgnoreCase(type) && tokensWithFailure.contains(token)) {
                alerts.add(createAlert(
                        "SUCCESS_AFTER_FAILURE",
                        "HIGH",
                        token,
                        timestampText,
                        "Successful download occurred after previous failure(s) on the same token."
                    ));
            }
        }

        Collections.reverse(alerts);
        return alerts;
    }

    private Map<String, Object> createAlert(
            String rule,
            String severity,
            String tokenRef,
            String timestamp,
            String message
    ) {
        Map<String, Object> alert = new LinkedHashMap<>();
        alert.put("rule", rule);
        alert.put("severity", severity);
        alert.put("tokenRef", tokenRef);
        alert.put("timestamp", timestamp);
        alert.put("message", message);
        return alert;
    }
}