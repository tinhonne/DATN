package com.goalguard.backend.dto.response.content;

import java.time.Instant;

public record SentNotificationResponse(int id, String title, String content, String type, String role,
                                       Instant createdAt, long recipientCount, String customTypeName) {}
