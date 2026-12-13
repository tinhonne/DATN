package com.goalguard.backend.dto.request.content;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;

public record NewsRequest(@NotBlank String name, String description, JsonNode image) {
    @AssertTrue(message = "image phải là giá trị đơn")
    public boolean isImageValid() {
        return image == null || image.isValueNode();
    }
}
