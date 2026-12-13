package com.goalguard.backend.auth;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.sql.Timestamp;
import java.util.Map;

final class AccountDtos {
    private AccountDtos() {
    }

    record Register(String email, String phone, String username, String password, String role) {
    }

    record RegisteredUser(long id, String username, String email, String phone, String role, String status) {
    }

    record Login(String email, String password) {
    }

    record LoginResponse(UserView user, String token, boolean status) {
    }

    record Email(String email) {
    }

    record Reset(String token, String newPassword) {
    }

    record Notification(String title, String content, String role) {
    }

    record Status(String message, boolean status) {
    }

    record Message(String message) {
    }

    record Data<T>(T data) {
    }

    record UserWrite(String email, String phone, String username, String password, String role, String status,
                     @JsonProperty("image_qr") String imageQr, Integer age, String gender) {
    }

    record CreatedUser(long id, String email, String phone, String username, String role, String status,
                       Integer age, String gender) {
    }

    record UserView(long id, String email, String phone, String username, String role, String status, String image,
                    @JsonProperty("created_at") Timestamp createdAt, @JsonProperty("updated_at") Timestamp updatedAt,
                    @JsonProperty("image_qr") String imageQr, Integer age, String gender) {
        static UserView from(UserEntity user) {
            return new UserView(user.id, user.email, user.phone, user.username, user.role, user.status, user.image,
                user.createdAt, user.updatedAt, user.imageQr, user.age, user.gender);
        }
    }

    record Profile(UserView user, long iat, long exp) {
    }

    record ProfileUpdate(String username, String email, String phone, String status, String imageQr,
                         String image, String role, boolean hasAge, Integer age, String gender) {
        static ProfileUpdate from(Map<String, Object> fields) {
            Object value = fields.get("age");
            Integer age = null;
            if (value instanceof Number number) {
                age = number.intValue();
            } else if (value instanceof String text) {
                age = Integer.valueOf(text);
            }
            return new ProfileUpdate(nonEmptyText(fields, "username"), nonEmptyText(fields, "email"),
                nonEmptyText(fields, "phone"), nonEmptyText(fields, "status"), nonEmptyText(fields, "image_qr"),
                nonEmptyText(fields, "image"), nonEmptyText(fields, "role"), fields.containsKey("age"), age,
                nonEmptyText(fields, "gender"));
        }

        boolean hasChanges() {
            return username != null || email != null || phone != null || status != null || imageQr != null
                || image != null || role != null || hasAge || gender != null;
        }

        private static String nonEmptyText(Map<String, Object> fields, String name) {
            return fields.get(name) instanceof String text && !text.isEmpty() ? text : null;
        }
    }

    record ChangePassword(String currentPassword, String newPassword) {
    }

    record EmployeeWrite(String username, String email, String password, String role, String status,
                         String employeeCode, Long userId) {
    }

    record EmployeeView(long id, String username, String email, String role, String status,
                        @JsonProperty("employee_code") String employeeCode, @JsonProperty("user_id") Long userId,
                        @JsonProperty("created_at") Timestamp createdAt, @JsonProperty("updated_at") Timestamp updatedAt) {
        static EmployeeView from(EmployeeEntity employee) {
            return new EmployeeView(employee.id, employee.username, employee.email, employee.role, employee.status,
                employee.employeeCode, employee.userId, employee.createdAt, employee.updatedAt);
        }
    }
}
