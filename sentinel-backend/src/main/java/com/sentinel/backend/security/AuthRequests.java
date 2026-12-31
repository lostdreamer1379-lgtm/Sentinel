package com.sentinel.backend.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record LoginRequest(
        @NotBlank @Size(max = 100) String username,
        @NotBlank @Size(max = 200) String password) {
}

record BootstrapAdminRequest(
        @NotBlank @Size(min = 3, max = 100) String username,
        @NotBlank @Size(min = 12, max = 200) String password) {
}

record CreateUserRequest(
        @NotBlank @Size(min = 3, max = 100) String username,
        @NotBlank @Size(min = 12, max = 200) String password,
        UserRole role) {
}

record UpdateUserRequest(UserRole role, Boolean enabled) {
}
