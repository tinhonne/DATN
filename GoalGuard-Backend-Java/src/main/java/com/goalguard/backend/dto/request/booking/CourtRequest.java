package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.goalguard.backend.dto.request.CreateRequest;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;

public final class CourtRequest extends BookingRequestFields {
    @JsonProperty("name")
    void name(String value) {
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
    void approvalStatus(String value) {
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

    @AssertTrue(message = "name phải có nội dung khi được gửi")
    public boolean isNameValid() {
        return !containsKey("name") || hasText("name");
    }

    @AssertTrue(message = "id_areas phải là số nguyên dương")
    public boolean isAreaIdValid() {
        return !containsKey("id_areas") || positiveId("id_areas");
    }

    @AssertTrue(message = "id_field_types phải là số nguyên dương")
    public boolean isFieldTypeIdValid() {
        return !containsKey("id_field_types") || positiveId("id_field_types");
    }

    @AssertTrue(message = "price không được âm")
    public boolean isPriceValid() {
        return get("price") == null || nonNegativeAmount("price");
    }

    @AssertTrue(message = "name, id_areas và id_field_types là bắt buộc", groups = CreateRequest.class)
    public boolean isCreateFieldsValid() {
        return hasText("name") && positiveId("id_areas") && positiveId("id_field_types");
    }

    @AssertTrue(message = "approval_status phải có nội dung khi được gửi")
    public boolean isApprovalStatusValid() {
        return !containsKey("approval_status") || hasText("approval_status");
    }

    @AssertTrue(message = "id_users phải là số nguyên dương khi có giá trị")
    public boolean isUserIdValid() {
        return get("id_users") == null || positiveId("id_users");
    }

    @Size(max = 255, message = "Tên sân không được vượt quá 255 ký tự")
    public String getName() {
        return textValue("name");
    }

    @Size(max = 255, message = "Trạng thái duyệt sân không được vượt quá 255 ký tự")
    public String getApprovalStatus() {
        return textValue("approval_status");
    }

    @Size(max = 255, message = "Trạng thái sân không được vượt quá 255 ký tự")
    public String getStatus() {
        return textValue("status");
    }

    @Size(max = 500, message = "Đường dẫn ảnh sân không được vượt quá 500 ký tự")
    public String getImage() {
        return textValue("image");
    }
}
