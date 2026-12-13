package com.goalguard.backend.dto.response.booking;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ReviewCreated(String message, @JsonProperty("id_reviews") Number id) {
}
