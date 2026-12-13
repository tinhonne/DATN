package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;

public final class CourtRequest extends BookingRequestFields {
    @JsonProperty("name")
    void name(Object value) {
        set("name", value);
    }

    @JsonProperty("id_areas")
    void idAreas(Object value) {
        set("id_areas", value);
    }

    @JsonProperty("id_field_types")
    void idFieldTypes(Object value) {
        set("id_field_types", value);
    }

    @JsonProperty("id_users")
    void idUsers(Object value) {
        set("id_users", value);
    }

    @JsonProperty("approval_status")
    void approvalStatus(Object value) {
        set("approval_status", value);
    }

    @JsonProperty("status")
    void status(Object value) {
        set("status", value);
    }

    @JsonProperty("price")
    void price(Object value) {
        set("price", value);
    }

    @JsonProperty("image")
    void image(Object value) {
        set("image", value);
    }

    @JsonProperty("description")
    void description(Object value) {
        set("description", value);
    }
}
