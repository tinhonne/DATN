package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;

public final class ResidenceRuleRequest extends BookingRequestFields {
    @JsonProperty("title")
    void title(Object value) {
        set("title", value);
    }

    @JsonProperty("content")
    void content(Object value) {
        set("content", value);
    }
}
