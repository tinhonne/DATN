package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;

public final class CatalogRequest extends BookingRequestFields {
    @JsonProperty("name")
    void name(Object value) {
        set("name", value);
    }

    @JsonProperty("type")
    void type(Object value) {
        set("type", value);
    }

    @JsonProperty("status")
    void status(Object value) {
        set("status", value);
    }
}
