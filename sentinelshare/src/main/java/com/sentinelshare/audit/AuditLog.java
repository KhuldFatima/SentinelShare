package com.sentinelshare.audit;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "audit_logs")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String tokenRef;

    @Column(nullable = false)
    private String eventType;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    private String actorInfo;

    @Column(length = 1000)
    private String details;

    protected AuditLog() {
    }

    public AuditLog(String tokenRef, String eventType, String actorInfo, String details) {
        this.tokenRef = tokenRef;
        this.eventType = eventType;
        this.timestamp = LocalDateTime.now();
        this.actorInfo = actorInfo;
        this.details = details;
    }

    public Long getId() { return id; }
    public String getTokenRef() { return tokenRef; }
    public String getEventType() { return eventType; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public String getActorInfo() { return actorInfo; }
    public String getDetails() { return details; }
}
