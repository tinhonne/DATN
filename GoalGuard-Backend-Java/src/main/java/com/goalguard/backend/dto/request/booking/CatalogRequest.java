package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.goalguard.backend.dto.request.CreateRequest;
import jakarta.validation.constraints.AssertTrue;

public final class CatalogRequest extends BookingRequestFields {
    @JsonProperty("name")
    void name(String value) {
        set("name", value);
    }

    @JsonProperty("type")
    void type(String value) {
        set("type", value);
    }

    @JsonProperty("status")
    void status(String value) {
        set("status", value);
    }

    @AssertTrue(message = "Tên danh mục là bắt buộc khi được gửi")
    public boolean isNameOrTypeValid() {
        return (!containsKey("name") || hasText("name")) && (!containsKey("type") || hasText("type"));
    }

    @AssertTrue(message = "Cần nhập tên danh mục và status", groups = CreateRequest.class)
    public boolean isCreateFieldsValid() {
        return (hasText("name") || hasText("type")) && hasText("status");
    }
}
