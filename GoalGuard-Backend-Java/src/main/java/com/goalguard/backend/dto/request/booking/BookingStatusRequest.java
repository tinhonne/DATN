package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.AssertTrue;

public final class BookingStatusRequest extends BookingRequestFields {
    @JsonProperty("status")
    void status(String value) {
        set("status", value);
    }

    @AssertTrue(message = "status là bắt buộc")
    public boolean isStatusValid() {
        return hasText("status");
    }
}
