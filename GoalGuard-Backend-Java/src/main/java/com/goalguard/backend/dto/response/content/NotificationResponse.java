package com.goalguard.backend.dto.response.content;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.sql.Timestamp;

public record NotificationResponse(Integer id, String title, String content,
                                   @JsonProperty("created_at") Timestamp createdAt,
                                   @JsonProperty("updated_at") Timestamp updatedAt,
                                   String role) {}
