package com.goalguard.backend.dto.request.auth;

public record ResetPasswordRequest(String token, String newPassword) {
}
