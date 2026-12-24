package com.sentinelshare.audit;

import org.springframework.stereotype.Service;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class LogSentinelService {

    private final AuditLogRepository auditLogRepository;

    public LogSentinelService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public List<Object> analyzeAlerts() {
        List<AuditLog> logs = auditLogRepository.findAllByOrderByTimestampAsc();
        List<Object> alerts = new ArrayList<>();

        Map<String, Integer> failedCountsByToken = new HashMap<>();
        Set<String> tokensWithFailure = new HashSet<>();

        for (AuditLog log : logs) {
            String token = log.getTokenRef();
            String type = log.getEventType();
            LocalTime time = log.getTimestamp().toLocalTime();

            if (time.isBefore(LocalTime.of(8, 0)) || time.isAfter(LocalTime.of(20, 0))) {
                if ("FILE_DOWNLOADED".equalsIgnoreCase(type) || "ACCESS_DENIED".equalsIgnoreCase(type)) {
                    alerts.add(createAlert(
                            "OFF_HOUR_ACCESS",
                            "MEDIUM",
                            token,
                            log.getTimestamp().toString(),
                            "Event " + type + " occurred outside standard hours (08:00-20:00)."
                    ));
                }
            }

            if ("ACCESS_DENIED".equalsIgnoreCase(type) || "INTEGRITY_FAILED".equalsIgnoreCase(type)) {
                tokensWithFailure.add(token);
                int count = failedCountsByToken.merge(token, 1, Integer::sum);
                if (count >= 3) {
                    alerts.add(createAlert(
                            "REPEATED_FAILED_ACCESS",
                            "HIGH",
                            token,
                            log.getTimestamp().toString(),
                            "Token has " + count + " failed access/integrity events recorded."
                    ));
                }
            }

            if ("FILE_DOWNLOADED".equalsIgnoreCase(type) && tokensWithFailure.contains(token)) {
                alerts.add(createAlert(
                        "SUCCESS_AFTER_FAILURE",
                        "HIGH",
                        token,
                        log.getTimestamp().toString(),
                        "Successful download occurred after previous failure(s) on the same token."
                ));
            }
        }

        Collections.reverse(alerts);
        return alerts;
    }

    private Map<String, Object> createAlert(String rule, String severity, String tokenRef, String timestamp, String message) {
        Map<String, Object> alert = new LinkedHashMap<>();
        alert.put("rule", rule);
        alert.put("severity", severity);
        alert.put("tokenRef", tokenRef);
        alert.put("timestamp", timestamp);
        alert.put("message", message);
        return alert;
    }
}