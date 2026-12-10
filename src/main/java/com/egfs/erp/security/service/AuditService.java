package com.egfs.erp.security.service;

import com.egfs.erp.security.domain.AuditEvent;
import com.egfs.erp.security.repository.AuditEventRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
public class AuditService {

    private final AuditEventRepository auditEventRepository;
    private final Clock clock = Clock.systemUTC();

    public AuditService(AuditEventRepository auditEventRepository) {
        this.auditEventRepository = auditEventRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String username, String eventType, String ipAddress, String details) {
        String safeUsername = username == null || username.isBlank() ? "anonymous" : username;
        auditEventRepository.save(new AuditEvent(Instant.now(clock), safeUsername, eventType, ipAddress, details));
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void recordBusinessEvent(String eventType, String details) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication == null ? "system" : authentication.getName();
        auditEventRepository.save(new AuditEvent(Instant.now(clock), username, eventType, null, details));
    }
}
