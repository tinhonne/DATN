package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.goalguard.backend.dto.request.CreateRequest;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;

public final class ProductRequest extends BookingRequestFields {
    @JsonProperty("name")
    void name(String value) {
        set("name", value);
    }

    @JsonProperty("price")
    void price(Object value) {
        set("price", value);
    }

    @JsonProperty("quantity")
    void quantity(Object value) {
        set("quantity", value);
    }

    @JsonProperty("status")
    void status(Object value) {
        set("status", value);
    }

    @JsonProperty("itemStatus")
    void itemStatus(Object value) {
        set("itemStatus", value);
    }

    @JsonProperty("id_product_type")
    void idProductType(Object value) {
        set("id_product_type", value);
    }

    @JsonProperty("id_users")
    void idUsers(Object value) {
        set("id_users", value);
    }

    @JsonProperty("id_user")
    void idUser(Object value) {
        set("id_user", value);
    }

    @JsonProperty("image")
    void image(Object value) {
        set("image", value);
    }

    @AssertTrue(message = "name phải có nội dung khi được gửi")
    public boolean isNameValid() {
        return !containsKey("name") || hasText("name");
    }

    @AssertTrue(message = "price không được âm hoặc null khi được gửi")
    public boolean isPriceValid() {
        return !containsKey("price") || nonNegativeAmount("price");
    }

    @AssertTrue(message = "quantity phải là số nguyên không âm")
    public boolean isQuantityValid() {
        return !containsKey("quantity") || integerInRange("quantity", 0, Integer.MAX_VALUE);
    }

    @AssertTrue(message = "name, price và quantity là bắt buộc", groups = CreateRequest.class)
    public boolean isCreateFieldsValid() {
        return hasText("name") && containsKey("price") && containsKey("quantity");
    }

    @AssertTrue(message = "Mã nhóm sản phẩm và mã người dùng phải là số nguyên dương khi có giá trị")
    public boolean isRelatedIdsValid() {
        return (get("id_product_type") == null || positiveId("id_product_type"))
            && (get("id_user") == null || positiveId("id_user"))
            && (get("id_users") == null || positiveId("id_users"));
    }

    @Size(max = 255, message = "Tên sản phẩm không được vượt quá 255 ký tự")
    public String getName() {
        return textValue("name");
    }

    @Size(max = 255, message = "Trạng thái sản phẩm không được vượt quá 255 ký tự")
    public String getStatus() {
        return textValue("status");
    }

    @Size(max = 255, message = "Tình trạng sản phẩm không được vượt quá 255 ký tự")
    public String getItemStatus() {
        return textValue("itemStatus");
    }

    @Size(max = 500, message = "Đường dẫn ảnh sản phẩm không được vượt quá 500 ký tự")
    public String getImage() {
        return textValue("image");
    }
}
