package com.goalguard.backend.dto.request.content;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateNewsRequest(
    @NotBlank(message = "Tên tin tức không được để trống")
    @Size(max = 255, message = "Tên tin tức không được vượt quá 255 ký tự")
    String name,

    String description,

    JsonNode image
) {
    @AssertTrue(message = "image phải là giá trị đơn")
    public boolean isImageValid() {
        return image == null || image.isValueNode();
    }

    @Size(max = 255, message = "Đường dẫn ảnh tin tức không được vượt quá 255 ký tự")
    public String getImageText() {
        var field = image;
        return field != null && field.isValueNode() && !field.isNull() ? field.asText() : null;
    }
}
