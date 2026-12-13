package com.goalguard.backend.dto.request.auth;

public record ChangePasswordRequest(String currentPassword, String newPassword) {
}
