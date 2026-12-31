package com.sentinel.backend.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecurityConfigTest {

    @Test
    void rejectsSigningSecretsShorterThan256Bits() {
        assertThatThrownBy(() -> new SecurityConfig().jwtSecretKey("too-short"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("at least 32 UTF-8 bytes");
    }

    @Test
    void mapsJwtRolesToSpringRoleAuthorities() {
        Instant issuedAt = Instant.now();
        Jwt jwt = new Jwt("test-token", issuedAt, issuedAt.plusSeconds(60),
                Map.of("alg", "HS256"), Map.of("sub", "operator", "roles", List.of("OPERATOR")));

        AbstractAuthenticationToken authentication =
                new SecurityConfig().jwtAuthenticationConverter().convert(jwt);

        assertThat(authentication).isNotNull();
        assertThat(authentication.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_OPERATOR");
    }

    @Test
    void enforcesReadOnlyViewerAndAdminOnlyManagementRoutes() {
        ApiAuthorizationManager policy = new ApiAuthorizationManager();
        TestingAuthenticationToken viewer = new TestingAuthenticationToken("viewer", "n/a", "ROLE_VIEWER");
        TestingAuthenticationToken operator = new TestingAuthenticationToken("operator", "n/a", "ROLE_OPERATOR");
        TestingAuthenticationToken admin = new TestingAuthenticationToken("admin", "n/a", "ROLE_ADMIN");

        assertThat(allowed(policy, viewer, "GET", "/api/v1/devices")).isTrue();
        assertThat(allowed(policy, viewer, "POST", "/api/v1/devices")).isFalse();
        assertThat(allowed(policy, operator, "POST", "/api/v1/devices")).isTrue();
        assertThat(allowed(policy, operator, "GET", "/api/v1/audit-events")).isFalse();
        assertThat(allowed(policy, admin, "GET", "/api/v1/audit-events")).isTrue();
        assertThat(allowed(policy, null, "POST", "/api/v1/auth/login")).isTrue();
        assertThat(allowed(policy, null, "GET", "/api/v1/devices")).isFalse();
    }

    private boolean allowed(ApiAuthorizationManager policy, TestingAuthenticationToken authentication,
                            String method, String path) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        RequestAuthorizationContext context = new RequestAuthorizationContext(request);
        return policy.check(() -> authentication, context).isGranted();
    }
}
