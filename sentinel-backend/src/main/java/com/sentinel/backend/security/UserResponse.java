package com.sentinel.backend.security;

import java.time.Instant;
import java.util.UUID;

record UserResponse(UUID id, String username, UserRole role, boolean enabled, Instant createdAt) {
    static UserResponse from(AppUserEntity user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getRole(),
                user.isEnabled(), user.getCreatedAt());
    }
}
