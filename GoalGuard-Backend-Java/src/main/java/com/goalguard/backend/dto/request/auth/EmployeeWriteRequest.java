package com.goalguard.backend.dto.request.auth;

public record EmployeeWriteRequest(String username, String email, String password, String role, String status,
                     String employeeCode, Long userId) {
}
