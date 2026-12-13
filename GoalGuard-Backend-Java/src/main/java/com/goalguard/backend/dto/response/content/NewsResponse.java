package com.goalguard.backend.dto.response.content;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.sql.Timestamp;

public record NewsResponse(Integer id, String name, String description, String image,
                           @JsonProperty("created_at") Timestamp createdAt,
                           @JsonProperty("updated_at") Timestamp updatedAt) {}
