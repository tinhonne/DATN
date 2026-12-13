package com.goalguard.backend.service.impl.auth;

import com.goalguard.backend.dto.response.auth.EmployeeResponse;
import com.goalguard.backend.dto.response.auth.UserResponse;
import com.goalguard.backend.entity.auth.EmployeeEntity;
import com.goalguard.backend.entity.auth.UserEntity;

final class AccountMapper {
    private AccountMapper() {
    }

    static UserResponse toUserResponse(UserEntity user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getPhone(), user.getUsername(), user.getRole(),
            user.getStatus(), user.getImage(), user.getCreatedAt(), user.getUpdatedAt(), user.getImageQr(),
            user.getAge(), user.getGender());
    }

    static EmployeeResponse toEmployeeResponse(EmployeeEntity employee) {
        return new EmployeeResponse(employee.getId(), employee.getUsername(), employee.getEmail(), employee.getRole(),
            employee.getStatus(), employee.getEmployeeCode(), employee.getUserId(), employee.getCreatedAt(),
            employee.getUpdatedAt());
    }
}
