package com.goalguard.backend.entity.auth;

import com.goalguard.backend.base.entity.BaseAuditedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "employees")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EmployeeEntity extends BaseAuditedEntity<Long> {
    private String username;
    private String email;
    @Getter(AccessLevel.NONE)
    private String password;
    private String role;
    private String status;
    @Column(name = "employee_code")
    private String employeeCode;
    @Column(name = "user_id")
    private Long userId;

    public EmployeeEntity(String username, String email, String password, String role, String status, String employeeCode, Long userId) {
        this.username = username;
        this.email = email;
        this.password = password;
        this.role = role;
        this.status = status;
        this.employeeCode = employeeCode;
        this.userId = userId;
    }
}
