package com.sentinelshare.controller;

import com.sentinelshare.audit.AuditLog;
import com.sentinelshare.audit.AuditLogRepository;
import com.sentinelshare.audit.LogSentinelService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private final AuditLogRepository auditLogRepository;
    private final LogSentinelService logSentinelService;

    public AuditController(AuditLogRepository auditLogRepository, LogSentinelService logSentinelService) {
        this.auditLogRepository = auditLogRepository;
        this.logSentinelService = logSentinelService;
    }

    @GetMapping("/logs")
    public List<AuditLog> getLogs(
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) String tokenRef) {
        boolean hasEvent = eventType != null && !eventType.isBlank();
        boolean hasToken = tokenRef != null && !tokenRef.isBlank();

        if (hasEvent && hasToken) {
            return auditLogRepository.findByEventTypeIgnoreCaseAndTokenRefOrderByTimestampDesc(eventType, tokenRef);
        } else if (hasEvent) {
            return auditLogRepository.findByEventTypeIgnoreCaseOrderByTimestampDesc(eventType);
        } else if (hasToken) {
            return auditLogRepository.findByTokenRefOrderByTimestampDesc(tokenRef);
        }
        return auditLogRepository.findAllByOrderByTimestampDesc();
    }

    @GetMapping("/alerts")
    public List<Object> getAlerts() {
        return logSentinelService.analyzeAlerts();
    }

    @GetMapping("/export/csv")
    public ResponseEntity<byte[]> exportCsv() {
        List<AuditLog> logs = auditLogRepository.findAllByOrderByTimestampAsc();
        StringBuilder sb = new StringBuilder();
        sb.append("ID,Timestamp,EventType,TokenRef,ActorInfo,Details\n");
        for (AuditLog log : logs) {
            sb.append(log.getId()).append(",")
              .append(escapeCsv(log.getTimestamp().toString())).append(",")
              .append(escapeCsv(log.getEventType())).append(",")
              .append(escapeCsv(log.getTokenRef())).append(",")
              .append(escapeCsv(log.getActorInfo())).append(",")
              .append(escapeCsv(log.getDetails())).append("\n");
        }
        byte[] bytes = sb.toString().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"sentinelshare-audit-log.csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(bytes);
    }

    @GetMapping("/export/txt")
    public ResponseEntity<byte[]> exportTxt() {
        List<AuditLog> logs = auditLogRepository.findAllByOrderByTimestampAsc();
        StringBuilder sb = new StringBuilder();
        sb.append("=== SentinelShare Read-Only Audit Logbook ===\n\n");
        for (AuditLog log : logs) {
            sb.append(String.format("[%s] #%d | %s | Token: %s | Actor: %s | %s%n",
                    log.getTimestamp(), log.getId(), log.getEventType(),
                    log.getTokenRef(), log.getActorInfo(), log.getDetails()));
        }
        byte[] bytes = sb.toString().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"sentinelshare-audit-log.txt\"")
                .contentType(MediaType.TEXT_PLAIN)
                .body(bytes);
    }

    private String escapeCsv(String value) {
        if (value == null) return "\"\"";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}