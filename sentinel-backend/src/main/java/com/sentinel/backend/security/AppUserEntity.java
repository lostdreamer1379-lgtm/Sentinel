package com.sentinel.backend.security;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "app_users")
class AppUserEntity {
    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 100)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected AppUserEntity() {
    }

    AppUserEntity(String username, String passwordHash, UserRole role) {
        this.id = UUID.randomUUID();
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.enabled = true;
        this.createdAt = Instant.now();
    }

    UUID getId() { return id; }
    String getUsername() { return username; }
    String getPasswordHash() { return passwordHash; }
    UserRole getRole() { return role; }
    boolean isEnabled() { return enabled; }
    Instant getCreatedAt() { return createdAt; }
    void setRole(UserRole role) { this.role = role; }
    void setEnabled(boolean enabled) { this.enabled = enabled; }
}
