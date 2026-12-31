package com.sentinel.backend.config;

import com.sentinel.backend.security.AuditEventFilter;
import com.sentinel.backend.web.ApiError;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.boot.web.servlet.FilterRegistrationBean;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

/**
 * Stateless bearer-token security for the JSON API.
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecretKey jwtSecretKey(@Value("${sentinel.security.jwt-secret}") String secret) {
        byte[] key = secret.getBytes(StandardCharsets.UTF_8);
        if (key.length < 32) {
            throw new IllegalStateException("SENTINEL_JWT_SECRET must contain at least 32 UTF-8 bytes");
        }
        return new SecretKeySpec(key, "HmacSHA256");
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey jwtSecretKey) {
        return NimbusJwtDecoder.withSecretKey(jwtSecretKey).macAlgorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("roles");
        authorities.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }

    @Bean
    ApiAuthorizationManager apiAuthorizationManager() {
        return new ApiAuthorizationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, AuditEventFilter auditEventFilter,
                                                   ObjectMapper objectMapper,
                                                   ApiAuthorizationManager authorizationManager) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().access(authorizationManager))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(jsonError(objectMapper, 401, "Unauthorized"))
                        .accessDeniedHandler(jsonDenied(objectMapper)))
                .oauth2ResourceServer(resource -> resource
                        .authenticationEntryPoint(jsonError(objectMapper, 401, "Unauthorized"))
                        .accessDeniedHandler(jsonDenied(objectMapper))
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .addFilterAfter(auditEventFilter, BearerTokenAuthenticationFilter.class);
        return http.build();
    }

    private AuthenticationEntryPoint jsonError(ObjectMapper objectMapper, int status, String error) {
        return (request, response, exception) -> {
            response.setStatus(status);
            response.setContentType("application/json");
            objectMapper.writeValue(response.getOutputStream(),
                    ApiError.of(status, error,
                            status == 401 ? "Authentication is required" : "Access is denied",
                            request.getRequestURI()));
        };
    }

    private AccessDeniedHandler jsonDenied(ObjectMapper objectMapper) {
        return (request, response, exception) -> {
            response.setStatus(403);
            response.setContentType("application/json");
            objectMapper.writeValue(response.getOutputStream(),
                    ApiError.of(403, "Forbidden", "Access is denied", request.getRequestURI()));
        };
    }

    @Bean
    FilterRegistrationBean<AuditEventFilter> auditFilterRegistration(AuditEventFilter filter) {
        FilterRegistrationBean<AuditEventFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }
}
