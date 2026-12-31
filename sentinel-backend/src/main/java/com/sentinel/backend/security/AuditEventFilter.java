package com.sentinel.backend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class AuditEventFilter extends OncePerRequestFilter {
    private final AuditEventService auditEventService;

    public AuditEventFilter(AuditEventService auditEventService) {
        this.auditEventService = auditEventService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        boolean administrativeRead = request.getMethod().equals("GET")
                && (path.startsWith("/api/v1/auth/users") || path.startsWith("/api/v1/audit-events"));
        boolean mutation = !request.getMethod().equals("GET")
                && !request.getMethod().equals("HEAD")
                && !request.getMethod().equals("OPTIONS");
        return !path.startsWith("/api/v1/") || (!mutation && !administrativeRead);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            filterChain.doFilter(request, response);
        } finally {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            String actor = authentication == null || authentication instanceof AnonymousAuthenticationToken
                    ? null : authentication.getName();
            String resource = request.getRequestURI();
            auditEventService.record(actor, request.getMethod(), resource,
                    response.getStatus() < 400 ? "SUCCESS" : "FAILURE");
        }
    }
}
