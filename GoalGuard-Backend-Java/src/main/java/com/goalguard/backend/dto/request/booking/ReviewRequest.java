package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.goalguard.backend.dto.request.CreateRequest;
import jakarta.validation.constraints.AssertTrue;

public final class ReviewRequest extends BookingRequestFields {
    @JsonProperty("rating")
    void rating(Object value) {
        set("rating", value);
    }

    @JsonProperty("review_text")
    void reviewText(String value) {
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

    @AssertTrue(message = "rating phải là số nguyên từ 1 đến 5")
    public boolean isRatingValid() {
        return !containsKey("rating") || integerInRange("rating", 1, 5);
    }

    @AssertTrue(message = "id_customer phải là số nguyên dương")
    public boolean isCustomerIdValid() {
        return !containsKey("id_customer") || positiveId("id_customer");
    }

    @AssertTrue(message = "id_courts phải là số nguyên dương")
    public boolean isCourtIdValid() {
        return !containsKey("id_courts") || positiveId("id_courts");
    }

    @AssertTrue(message = "rating, id_customer và id_courts là bắt buộc", groups = CreateRequest.class)
    public boolean isCreateFieldsValid() {
        return containsKey("rating") && positiveId("id_customer") && positiveId("id_courts");
    }
}
