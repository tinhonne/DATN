package com.goalguard.backend.dto.response.content;

public record NotificationCreatedResponse(String message, boolean status, int recipientCount) {}
