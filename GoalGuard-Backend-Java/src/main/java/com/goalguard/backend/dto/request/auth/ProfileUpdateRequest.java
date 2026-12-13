package com.goalguard.backend.dto.request.auth;

import com.fasterxml.jackson.annotation.JsonCreator;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Map;

public record ProfileUpdateRequest(
    @Size(max = 255, message = "Tên người dùng không được vượt quá 255 ký tự")
    String username,

    @Email(message = "Email không đúng định dạng")
    @Size(max = 255, message = "Email không được vượt quá 255 ký tự")
    String email,

    @Size(max = 255, message = "Số điện thoại không được vượt quá 255 ký tự")
    String phone,

    @Size(max = 255, message = "Trạng thái không được vượt quá 255 ký tự")
    String status,

    @Size(max = 255, message = "Ảnh QR không được vượt quá 255 ký tự")
    String imageQr,

    @Size(max = 255, message = "Đường dẫn ảnh không được vượt quá 255 ký tự")
    String image,

    @Size(max = 255, message = "Vai trò không được vượt quá 255 ký tự")
    String role,

    boolean hasAge,

    @PositiveOrZero(message = "Tuổi không được âm")
    Integer age,

    @Size(max = 20, message = "Giới tính không được vượt quá 20 ký tự")
    String gender
) {
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static ProfileUpdateRequest from(Map<String, Object> fields) {
        Integer age = parseAge(fields.get("age"));
        return new ProfileUpdateRequest(nonEmptyText(fields, "username"), nonEmptyText(fields, "email"),
            nonEmptyText(fields, "phone"), nonEmptyText(fields, "status"), nonEmptyText(fields, "image_qr"),
            nonEmptyText(fields, "image"), nonEmptyText(fields, "role"), fields.containsKey("age"), age,
            nonEmptyText(fields, "gender"));
    }

    public boolean hasChanges() {
        return username != null || email != null || phone != null || status != null || imageQr != null
            || image != null || role != null || hasAge || gender != null;
    }

    private static Integer parseAge(Object value) {
        if (value == null) {
            return null;
        }
        if (!(value instanceof Number || value instanceof String)) {
            throw new IllegalArgumentException("age phải là số nguyên");
        }
        return new BigDecimal(value.toString()).intValueExact();
    }

    private static String nonEmptyText(Map<String, Object> fields, String name) {
        return fields.get(name) instanceof String text && !text.isEmpty() ? text : null;
    }
}
