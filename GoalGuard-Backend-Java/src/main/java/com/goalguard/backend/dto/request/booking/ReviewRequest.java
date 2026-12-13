package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;

public final class ReviewRequest extends BookingRequestFields {
    @JsonProperty("rating")
    void rating(Object value) {
        set("rating", value);
    }

    @JsonProperty("review_text")
    void reviewText(Object value) {
        set("review_text", value);
    }

    @JsonProperty("id_customer")
    void idCustomer(Object value) {
        set("id_customer", value);
    }

    @JsonProperty("id_courts")
    void idCourts(Object value) {
        set("id_courts", value);
    }
}
