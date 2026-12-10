package com.egfs.erp.security.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "audit_event")
public class AuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(nullable = false, length = 80)
    private String username;

    @Column(name = "event_type", nullable = false, length = 60)
    private String eventType;

    @Column(name = "ip_address", length = 64)
    private String ipAddress;

    @Column(length = 1000)
    private String details;

    protected AuditEvent() {
    }

    public AuditEvent(Instant occurredAt, String username, String eventType, String ipAddress, String details) {
        this.occurredAt = occurredAt;
        this.username = username;
        this.eventType = eventType;
        this.ipAddress = ipAddress;
        this.details = details;
    }

    public Long getId() {
        return id;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public String getUsername() {
        return username;
    }

    public String getEventType() {
        return eventType;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public String getDetails() {
        return details;
    }
}
