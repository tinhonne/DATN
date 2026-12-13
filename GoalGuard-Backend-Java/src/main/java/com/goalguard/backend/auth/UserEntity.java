package com.goalguard.backend.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.sql.Timestamp;

@Entity
@Table(name = "users")
class UserEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    String email;
    String phone;
    String username;
    String password;
    String role;
    String status;
    @Column(insertable = false)
    String image;
    @Column(name = "created_at", insertable = false, updatable = false)
    Timestamp createdAt;
    @Column(name = "updated_at", insertable = false, updatable = false)
    Timestamp updatedAt;
    @Column(name = "image_qr")
    String imageQr;
    Integer age;
    String gender;

    protected UserEntity() {
    }

    UserEntity(String email, String phone, String username, String password, String role, String status, Integer age, String gender) {
        this.email = email;
        this.phone = phone;
        this.username = username;
        this.password = password;
        this.role = role;
        this.status = status;
        this.age = age;
        this.gender = gender;
    }
}
