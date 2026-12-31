package com.sentinel.backend.config;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

import java.util.function.Supplier;

final class ApiAuthorizationManager implements AuthorizationManager<RequestAuthorizationContext> {

    @Override
    public AuthorizationDecision check(Supplier<Authentication> authenticationSupplier,
                                       RequestAuthorizationContext context) {
        String path = context.getRequest().getRequestURI();
        String method = context.getRequest().getMethod();
        if (isPublic(path)) {
            return new AuthorizationDecision(true);
        }

        Authentication authentication = authenticationSupplier.get();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return new AuthorizationDecision(false);
        }
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
        boolean operator = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_OPERATOR"));
        boolean viewer = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_VIEWER"));

        if (path.startsWith("/api/v1/auth/users") || path.startsWith("/api/v1/audit-events")) {
            return new AuthorizationDecision(admin);
        }
        if (path.startsWith("/api/v1/")) {
            return new AuthorizationDecision(method.equals("GET") ? admin || operator || viewer : admin || operator);
        }
        return new AuthorizationDecision(false);
    }

    private boolean isPublic(String path) {
        return path.equals("/error")
                || path.equals("/actuator/health")
                || path.equals("/api/v1/status")
                || path.equals("/api/v1/auth/login")
                || path.equals("/api/v1/auth/bootstrap");
    }
}
