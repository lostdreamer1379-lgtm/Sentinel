package com.sentinel.backend.security;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
class AuthController {
    private final AuthenticationService authenticationService;

    AuthController(AuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    @PostMapping("/bootstrap")
    @ResponseStatus(HttpStatus.CREATED)
    UserResponse bootstrap(@Valid @RequestBody BootstrapAdminRequest request) {
        return authenticationService.bootstrapAdmin(request);
    }

    @PostMapping("/login")
    AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authenticationService.login(request);
    }

    @GetMapping("/me")
    UserResponse currentUser(@AuthenticationPrincipal Jwt jwt) {
        return authenticationService.currentUser(jwt.getSubject());
    }

    @GetMapping("/users")
    List<UserResponse> users() {
        return authenticationService.listUsers();
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    UserResponse createUser(@Valid @RequestBody CreateUserRequest request) {
        return authenticationService.create(request.username(), request.password(), request.role());
    }

    @PatchMapping("/users/{id}")
    UserResponse updateUser(@PathVariable UUID id, @RequestBody UpdateUserRequest request) {
        return authenticationService.update(id, request);
    }
}
