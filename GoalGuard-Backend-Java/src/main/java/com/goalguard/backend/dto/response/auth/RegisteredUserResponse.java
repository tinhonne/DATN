package com.goalguard.backend.dto.response.auth;

public record RegisteredUserResponse(long id, String username, String email, String phone, String role, String status) {
}
