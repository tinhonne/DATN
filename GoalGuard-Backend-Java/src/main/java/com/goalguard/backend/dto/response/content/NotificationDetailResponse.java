package com.goalguard.backend.dto.response.content;

public record NotificationDetailResponse(Integer id, String type, String title, String summary, String content,
                                         String referenceType, Long referenceId, java.time.OffsetDateTime createdAt,
                                         java.time.OffsetDateTime readAt, String customTypeName) {}
