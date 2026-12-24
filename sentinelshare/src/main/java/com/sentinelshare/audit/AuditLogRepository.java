package com.sentinelshare.audit;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findByEventTypeIgnoreCaseOrderByTimestampDesc(String eventType);
    List<AuditLog> findByTokenRefOrderByTimestampDesc(String tokenRef);
    List<AuditLog> findByEventTypeIgnoreCaseAndTokenRefOrderByTimestampDesc(String eventType, String tokenRef);
    List<AuditLog> findAllByOrderByTimestampDesc();
    List<AuditLog> findAllByOrderByTimestampAsc();
}