package com.goalguard.backend.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.sql.Timestamp;

@Entity
@Table(name = "employees")
class EmployeeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    String username;
    String email;
    String password;
    String role;
    String status;
    @Column(name = "employee_code")
    String employeeCode;
    @Column(name = "user_id")
    Long userId;
    @Column(name = "created_at", insertable = false, updatable = false)
    Timestamp createdAt;
    @Column(name = "updated_at", insertable = false, updatable = false)
    Timestamp updatedAt;

    protected EmployeeEntity() {
    }

    EmployeeEntity(String username, String email, String password, String role, String status, String employeeCode, Long userId) {
        this.username = username;
        this.email = email;
        this.password = password;
        this.role = role;
        this.status = status;
        this.employeeCode = employeeCode;
        this.userId = userId;
    }
}
