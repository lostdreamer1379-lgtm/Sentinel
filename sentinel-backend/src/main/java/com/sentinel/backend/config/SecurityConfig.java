package com.sentinel.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Baseline security configuration for Phase 1.
 *
 * <p>Full authentication, password hashing, and ADMIN/OPERATOR/VIEWER
 * role-based access control are Phase 7 scope (Section 5.10 of the product
 * brief). Until then: CSRF is disabled because Sentinel is a stateless JSON
 * API consumed by a separate frontend origin (not a server-rendered form
 * app, which is what CSRF protection exists for), and every endpoint is
 * permitted so that Phase 1 through Phase 6 can be built and demonstrated
 * without a login wall blocking manual testing. This is intentionally
 * temporary and is called out in every phase document until Phase 7
 * replaces it with real authorization rules.</p>
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
        return http.build();
    }
}
