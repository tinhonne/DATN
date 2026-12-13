package com.goalguard.backend.dto.request.content;

import com.fasterxml.jackson.databind.JsonNode;

public record NewsRequest(String name, String description, JsonNode image) {}
