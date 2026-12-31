package com.sentinel.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Binds {@code sentinel.cors.allowed-origins} from application.yml. A
 * dedicated properties record (rather than reading {@code @Value} strings
 * scattered through config classes) keeps all CORS configuration validated
 * and documented in one place.
 */
@ConfigurationProperties(prefix = "sentinel.cors")
public record CorsProperties(List<String> allowedOrigins) {
}
