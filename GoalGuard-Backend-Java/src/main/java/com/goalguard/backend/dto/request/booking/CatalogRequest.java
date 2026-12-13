package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.goalguard.backend.dto.request.CreateRequest;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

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

    @AssertTrue(message = "Cần nhập tên danh mục hoặc tên loại sân", groups = CreateRequest.class)
    public boolean isCreateFieldsValid() {
        return hasText("name") || hasText("type");
    }

    @Size(max = 255, message = "Tên danh mục không được vượt quá 255 ký tự")
    public String getName() {
        return textValue("name");
    }

    @Size(max = 255, message = "Tên loại sân không được vượt quá 255 ký tự")
    public String getType() {
        return textValue("type");
    }

    @NotBlank(message = "Trạng thái danh mục không được để trống", groups = CreateRequest.class)
    @Size(max = 255, message = "Trạng thái danh mục không được vượt quá 255 ký tự")
    public String getStatus() {
        return textValue("status");
    }
}
