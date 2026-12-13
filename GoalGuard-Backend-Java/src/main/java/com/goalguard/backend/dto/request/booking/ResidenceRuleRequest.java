package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class ResidenceRuleRequest extends BookingRequestFields {
    @JsonProperty("title")
    void title(String value) {
        set("title", value);
    }

    @JsonProperty("content")
    void content(String value) {
        set("content", value);
    }

    @NotBlank(message = "Tiêu đề nội quy không được để trống")
    @Size(max = 255, message = "Tiêu đề nội quy không được vượt quá 255 ký tự")
    public String getTitle() {
        return textValue("title");
    }
}
