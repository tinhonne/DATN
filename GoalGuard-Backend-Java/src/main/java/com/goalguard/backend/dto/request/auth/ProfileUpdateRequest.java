package com.goalguard.backend.dto.request.auth;

import com.fasterxml.jackson.annotation.JsonCreator;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.Map;

public record ProfileUpdateRequest(String username, @Email String email, String phone, String status, String imageQr,
                     String image, String role, boolean hasAge, @PositiveOrZero Integer age, String gender) {
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static ProfileUpdateRequest from(Map<String, Object> fields) {
        Object value = fields.get("age");
        Integer age = null;
        if (value instanceof Number number) {
            age = number.intValue();
        } else if (value instanceof String text) {
            age = Integer.valueOf(text);
        }
        return new ProfileUpdateRequest(nonEmptyText(fields, "username"), nonEmptyText(fields, "email"),
            nonEmptyText(fields, "phone"), nonEmptyText(fields, "status"), nonEmptyText(fields, "image_qr"),
            nonEmptyText(fields, "image"), nonEmptyText(fields, "role"), fields.containsKey("age"), age,
            nonEmptyText(fields, "gender"));
    }

    public boolean hasChanges() {
        return username != null || email != null || phone != null || status != null || imageQr != null
            || image != null || role != null || hasAge || gender != null;
    }

    private static String nonEmptyText(Map<String, Object> fields, String name) {
        return fields.get(name) instanceof String text && !text.isEmpty() ? text : null;
    }
}
