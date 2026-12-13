package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.AssertTrue;

public final class ResidenceRuleRequest extends BookingRequestFields {
    @JsonProperty("title")
    void title(String value) {
        set("title", value);
    }

    @JsonProperty("content")
    void content(String value) {
        set("content", value);
    }

    @AssertTrue(message = "title là bắt buộc")
    public boolean isTitleValid() {
        return hasText("title");
    }
}
