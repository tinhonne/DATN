package com.goalguard.backend.dto.response.auth;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.sql.Timestamp;

public record EmployeeResponse(long id, String username, String email, String role, String status,
                    @JsonProperty("employee_code") String employeeCode, @JsonProperty("user_id") Long userId,
                    @JsonProperty("created_at") Timestamp createdAt, @JsonProperty("updated_at") Timestamp updatedAt) {
}
