package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;

public final class BookingRequest extends BookingRequestFields {
    @JsonProperty("user_id")
    void userId(Object value) {
        set("user_id", value);
    }

    @JsonProperty("court_id")
    void courtId(Object value) {
        set("court_id", value);
    }

    @JsonProperty("booking_date")
    void bookingDate(Object value) {
        set("booking_date", value);
    }

    @JsonProperty("start_time")
    void startTime(Object value) {
        set("start_time", value);
    }

    @JsonProperty("end_time")
    void endTime(Object value) {
        set("end_time", value);
    }

    @JsonProperty("payment_method")
    void paymentMethod(Object value) {
        set("payment_method", value);
    }
}
