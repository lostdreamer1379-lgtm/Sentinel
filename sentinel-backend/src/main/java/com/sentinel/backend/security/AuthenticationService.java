package com.sentinel.backend.security;

import com.sentinel.core.exception.EntityNotFoundException;
import com.sentinel.core.exception.InvalidDomainStateException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
class AuthenticationService {
    private static final long BOOTSTRAP_LOCK_ID = 72_018_202_6L;

    private final AppUserRepository users;
    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final long tokenLifetimeMinutes;

    AuthenticationService(AppUserRepository users, JdbcTemplate jdbc,
                          PasswordEncoder passwordEncoder, JwtEncoder jwtEncoder,
                          @Value("${sentinel.security.token-lifetime-minutes:60}") long tokenLifetimeMinutes) {
        this.users = users;
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        if (tokenLifetimeMinutes < 5 || tokenLifetimeMinutes > 1440) {
            throw new IllegalStateException("Token lifetime must be between 5 and 1440 minutes");
        }
        this.tokenLifetimeMinutes = tokenLifetimeMinutes;
    }

    @Transactional
    UserResponse bootstrapAdmin(BootstrapAdminRequest request) {
        jdbc.execute("SELECT pg_advisory_xact_lock(" + BOOTSTRAP_LOCK_ID + ")");
        if (users.count() != 0) {
            throw new InvalidDomainStateException("Initial administrator has already been created");
        }
        return UserResponse.from(createUser(request.username(), request.password(), UserRole.ADMIN));
    }

    @Transactional(readOnly = true)
    AuthResponse login(LoginRequest request) {
        AppUserEntity user = users.findByUsernameIgnoreCase(normalize(request.username()))
                .filter(AppUserEntity::isEnabled)
                .filter(candidate -> passwordEncoder.matches(request.password(), candidate.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));

        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plus(tokenLifetimeMinutes, ChronoUnit.MINUTES);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("sentinel")
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .subject(user.getUsername())
                .claim("userId", user.getId().toString())
                .claim("roles", List.of(user.getRole().name()))
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new AuthResponse(token, "Bearer", tokenLifetimeMinutes * 60, UserResponse.from(user));
    }

    @Transactional
    UserResponse create(String username, String password, UserRole role) {
        if (role == null) {
            throw new InvalidDomainStateException("User role must not be null");
        }
        return UserResponse.from(createUser(username, password, role));
    }

    @Transactional(readOnly = true)
    List<UserResponse> listUsers() {
        return users.findAll().stream()
                .map(UserResponse::from)
                .toList();
    }

    @Transactional
    UserResponse update(UUID id, UpdateUserRequest request) {
        AppUserEntity user = users.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User", id));
        UserRole resultingRole = request.role() == null ? user.getRole() : request.role();
        boolean resultingEnabled = request.enabled() == null ? user.isEnabled() : request.enabled();
        boolean currentlyEnabledAdmin = user.getRole() == UserRole.ADMIN && user.isEnabled();
        if (currentlyEnabledAdmin && (resultingRole != UserRole.ADMIN || !resultingEnabled)
                && users.countByRoleAndEnabled(UserRole.ADMIN, true) <= 1) {
            throw new InvalidDomainStateException("At least one enabled administrator must remain");
        }
        user.setRole(resultingRole);
        user.setEnabled(resultingEnabled);
        return UserResponse.from(users.save(user));
    }

    @Transactional(readOnly = true)
    UserResponse currentUser(String username) {
        return users.findByUsernameIgnoreCase(username)
                .map(UserResponse::from)
                .orElseThrow(() -> new EntityNotFoundException("User", username));
    }

    private AppUserEntity createUser(String username, String password, UserRole role) {
        String normalized = normalize(username);
        if (normalized.length() < 3 || password == null || password.length() < 12) {
            throw new InvalidDomainStateException("Username must contain at least 3 characters and password at least 12");
        }
        if (users.existsByUsernameIgnoreCase(normalized)) {
            throw new InvalidDomainStateException("Username is already registered");
        }
        return users.save(new AppUserEntity(normalized, passwordEncoder.encode(password), role));
    }

    private String normalize(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }
}
