package com.goalguard.backend.content;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.sql.Timestamp;
import java.util.List;

final class NotificationDto {
    private NotificationDto() {}

    record Request(String title, String content, String role, List<String> emails) {}

    record Response(Integer id, String title, String content,
                    @JsonProperty("created_at") Timestamp createdAt,
                    @JsonProperty("updated_at") Timestamp updatedAt,
                    String role) {
        static Response from(NotificationEntity notification) {
            return new Response(notification.id, notification.title, notification.content,
                notification.createdAt, notification.updatedAt, notification.role);
        }
    }

    record Created(String message, boolean status) {}
}
