package com.goalguard.backend.dto.request.auth;

public record RegisterRequest(String email, String phone, String username, String password, String role) {
}
