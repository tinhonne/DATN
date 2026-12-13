package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;

public final class BookingStatusRequest extends BookingRequestFields {
    @JsonProperty("status")
    void status(Object value) {
        set("status", value);
    }
}
