package com.sentinel.backend.security;

record AuthResponse(String accessToken, String tokenType, long expiresInSeconds, UserResponse user) {
}
