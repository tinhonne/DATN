package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class BookingStatusRequest extends BookingRequestFields {
    @JsonProperty("status")
    void status(String value) {
        set("status", value);
    }

    @NotBlank(message = "Trạng thái đặt sân không được để trống")
    @Size(max = 255, message = "Trạng thái đặt sân không được vượt quá 255 ký tự")
    public String getStatus() {
        return textValue("status");
    }
}
