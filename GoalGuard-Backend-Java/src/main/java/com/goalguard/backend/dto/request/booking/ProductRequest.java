package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;

public final class ProductRequest extends BookingRequestFields {
    @JsonProperty("name")
    void name(Object value) {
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
}
