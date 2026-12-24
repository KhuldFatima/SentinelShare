package com.sentinelshare.controller;

import com.sentinelshare.audit.AuditLog;
import com.sentinelshare.audit.AuditLogRepository;
import com.sentinelshare.audit.LogSentinelService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private final AuditLogRepository auditLogRepository;
    private final LogSentinelService logSentinelService;

    public AuditController(AuditLogRepository auditLogRepository,
                           LogSentinelService logSentinelService) {
        this.auditLogRepository = auditLogRepository;
        this.logSentinelService = logSentinelService;
    }

    /**
     * Temporary admin role guard.
     * Replace with Iman's finalized session/Spring Security check once merged.
     */
    private ResponseEntity<?> checkAdmin(String roleHeader) {
        if (roleHeader == null || roleHeader.isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Authentication required"));
        }
        if (!"ADMIN".equalsIgnoreCase(roleHeader)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Admin access required"));
        }
        return null; // Access granted
    }

    @GetMapping("/logs")
    public ResponseEntity<?> getLogs(
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        ResponseEntity<?> denied = checkAdmin(role);
        if (denied != null) return denied;

        List<AuditLog> logs = auditLogRepository.findAll();
        return ResponseEntity.ok(logs);
    }

    @GetMapping("/alerts")
    public ResponseEntity<?> getAlerts(
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        ResponseEntity<?> denied = checkAdmin(role);
        if (denied != null) return denied;

        return ResponseEntity.ok(logSentinelService.analyzeAlerts());}
    @GetMapping("/export/csv")
    public ResponseEntity<?> exportCsv(
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        ResponseEntity<?> denied = checkAdmin(role);
        if (denied != null) return denied;

        String csv = buildCsv(auditLogRepository.findAll());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"audit_logs.csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    @GetMapping("/export/txt")
    public ResponseEntity<?> exportTxt(
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        ResponseEntity<?> denied = checkAdmin(role);
        if (denied != null) return denied;

        String txt = buildTxt(auditLogRepository.findAll());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"audit_logs.txt\"")
                .contentType(MediaType.TEXT_PLAIN)
                .body(txt);
    }

    private String buildCsv(List<AuditLog> logs) {
        StringBuilder sb = new StringBuilder("id,eventType,tokenRef,timestamp,details\n");
        for (AuditLog log : logs) {
            sb.append(log.getId()).append(",")
              .append(escapeCsv(log.getEventType())).append(",")
              .append(escapeCsv(log.getTokenRef())).append(",")
              .append(escapeCsv(String.valueOf(log.getTimestamp()))).append(",")
              .append(escapeCsv(log.getDetails())).append("\n");
        }
        return sb.toString();
    }

    private String buildTxt(List<AuditLog> logs) {
        StringBuilder sb = new StringBuilder("=== SentinelShare Audit Logs ===\n");
        for (AuditLog log : logs) {
            sb.append("[").append(log.getTimestamp()).append("] ")
              .append(log.getEventType()).append(" | Ref: ")
              .append(log.getTokenRef()).append(" | ")
              .append(log.getDetails()).append("\n");
        }
        return sb.toString();
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}