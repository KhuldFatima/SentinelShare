package com.sentinelshare.audit;

import org.springframework.stereotype.Service;

@Service
public class AuditLoggerService {

    private final AuditLogRepository auditLogRepository;

    public AuditLoggerService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public AuditLog log(String tokenRef, String eventType, String details) {
        return log(tokenRef, eventType, "SYSTEM", details);
    }

    public AuditLog log(String tokenRef, String eventType, String actorInfo, String details) {
        String safeToken = (tokenRef == null || tokenRef.isBlank()) ? "N/A" : tokenRef;
        String safeActor = (actorInfo == null || actorInfo.isBlank()) ? "SYSTEM" : actorInfo;
        String safeDetails = (details == null) ? "" : details;
        AuditLog entry = new AuditLog(safeToken, eventType, safeActor, safeDetails);
        return auditLogRepository.save(entry);
    }
}