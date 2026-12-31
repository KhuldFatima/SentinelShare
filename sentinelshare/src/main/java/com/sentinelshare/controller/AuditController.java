package com.sentinelshare.controller;

import com.sentinelshare.audit.AuditLog;
import com.sentinelshare.audit.AuditLogRepository;
import com.sentinelshare.audit.LogSentinelService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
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

    private ResponseEntity<?> checkAdmin(HttpSession session) {
        Object role = session == null ? null : session.getAttribute("role");
        if (role == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Authentication required"));
        }
        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Admin access required"));
        }
        return null;
    }

    @GetMapping("/logs")
    public ResponseEntity<?> getLogs(
            HttpSession session,
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) String tokenRef,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate
    ) {
        ResponseEntity<?> denied = checkAdmin(session);
        if (denied != null) return denied;

        List<AuditLog> filtered = filterLogs(auditLogRepository.findAll(), eventType, tokenRef, startDate, endDate);
        return ResponseEntity.ok(filtered);
    }

    @GetMapping("/alerts")
    public ResponseEntity<?> getAlerts(HttpSession session) {
        ResponseEntity<?> denied = checkAdmin(session);
        if (denied != null) return denied;

        return ResponseEntity.ok(logSentinelService.analyzeAlerts());
    }

    @GetMapping("/export/csv")
    public ResponseEntity<?> exportCsv(
            HttpSession session,
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) String tokenRef,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate
    ) {
        ResponseEntity<?> denied = checkAdmin(session);
        if (denied != null) return denied;

        List<AuditLog> filtered = filterLogs(auditLogRepository.findAll(), eventType, tokenRef, startDate, endDate);
        String csv = buildCsv(filtered);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"audit_logs.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv);
    }

    @GetMapping("/export/txt")
    public ResponseEntity<?> exportTxt(
            HttpSession session,
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) String tokenRef,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate
    ) {
        ResponseEntity<?> denied = checkAdmin(session);
        if (denied != null) return denied;

        List<AuditLog> filtered = filterLogs(auditLogRepository.findAll(), eventType, tokenRef, startDate, endDate);
        String txt = buildTxt(filtered);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"audit_logs.txt\"")
                .contentType(new MediaType("text", "plain", StandardCharsets.UTF_8))
                .body(txt);
    }

    private List<AuditLog> filterLogs(
            List<AuditLog> logs,
            String eventType,
            String tokenRef,
            String startDate,
            String endDate
    ) {
        if (logs == null || logs.isEmpty()) {
            return List.of();
        }

        String normalizedEvent = (eventType == null || eventType.isBlank()) ? null : eventType.trim();
        String normalizedToken = (tokenRef == null || tokenRef.isBlank()) ? null : tokenRef.trim().toLowerCase();
        LocalDateTime start = parseDateBoundary(startDate, false);
        LocalDateTime end = parseDateBoundary(endDate, true);

        return logs.stream()
                .filter(log -> log != null)
                .filter(log -> normalizedEvent == null
                        || (log.getEventType() != null && log.getEventType().equalsIgnoreCase(normalizedEvent)))
                .filter(log -> normalizedToken == null
                        || (log.getTokenRef() != null && log.getTokenRef().toLowerCase().contains(normalizedToken)))
                .filter(log -> {
                    if (start == null && end == null) return true;
                    LocalDateTime ts = log.getTimestamp();
                    if (ts == null) return false;
                    if (start != null && ts.isBefore(start)) return false;
                    if (end != null && ts.isAfter(end)) return false;
                    return true;
                })
                .toList();
    }

    private LocalDateTime parseDateBoundary(String raw, boolean endOfDay) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            LocalDate date = LocalDate.parse(raw.trim());
            return endOfDay ? date.atTime(LocalTime.MAX) : date.atStartOfDay();
        } catch (Exception ignored) {
            return null;
        }
    }

    private String buildCsv(List<AuditLog> logs) {
        StringBuilder sb = new StringBuilder("id,eventType,tokenRef,timestamp,actorInfo,details\n");
        for (AuditLog log : logs) {
            sb.append(log.getId() == null ? "" : log.getId()).append(",")
              .append(escapeCsv(log.getEventType())).append(",")
              .append(escapeCsv(log.getTokenRef())).append(",")
              .append(escapeCsv(log.getTimestamp() == null ? "" : log.getTimestamp().toString())).append(",")
              .append(escapeCsv(log.getActorInfo())).append(",")
              .append(escapeCsv(log.getDetails())).append("\n");
        }
        return sb.toString();
    }

    private String buildTxt(List<AuditLog> logs) {
        StringBuilder sb = new StringBuilder("=== SentinelShare Audit Logs ===\n");
        if (logs.isEmpty()) {
            sb.append("No audit records found.\n");
            return sb.toString();
        }
        for (AuditLog log : logs) {
            sb.append("[").append(log.getTimestamp() == null ? "-" : log.getTimestamp()).append("] ")
              .append(log.getEventType() == null ? "-" : log.getEventType())
              .append(" | Ref: ").append(log.getTokenRef() == null ? "-" : log.getTokenRef())
              .append(" | Actor: ").append(log.getActorInfo() == null ? "-" : log.getActorInfo())
              .append(" | ").append(log.getDetails() == null ? "" : log.getDetails())
              .append("\n");
        }
        return sb.toString();
    }

    private String escapeCsv(String value) {
        if (value == null) return "\"\"";
        String safe = value;
        if (!safe.isEmpty()) {
            char first = safe.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                safe = "'" + safe;
            }
        }
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }
}