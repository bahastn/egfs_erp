package com.egfs.erp.security;

import com.egfs.erp.security.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;

@Component
public class SecurityAuditListener implements LogoutHandler {

    private final AuditService auditService;

    public SecurityAuditListener(AuditService auditService) {
        this.auditService = auditService;
    }

    @EventListener
    public void onAuthenticationSuccess(AuthenticationSuccessEvent event) {
        auditService.record(event.getAuthentication().getName(), "LOGIN_SUCCESS", null, null);
    }

    @EventListener
    public void onAuthenticationFailure(AbstractAuthenticationFailureEvent event) {
        auditService.record(event.getAuthentication().getName(), "LOGIN_FAILURE", null,
                event.getException().getClass().getSimpleName());
    }

    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        Authentication current = authentication == null ? SecurityContextHolder.getContext().getAuthentication() : authentication;
        String username = current == null ? "anonymous" : current.getName();
        auditService.record(username, "LOGOUT", request.getRemoteAddr(), null);
    }
}
