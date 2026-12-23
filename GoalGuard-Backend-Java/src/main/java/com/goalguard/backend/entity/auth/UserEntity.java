package com.goalguard.backend.entity.auth;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.goalguard.backend.base.entity.BaseAuditedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserEntity extends BaseAuditedEntity<Long> {
    private String email;
    private String phone;
    private String username;
    @JsonIgnore
    private String password;
    private String role;
    private String status;
    @Column(insertable = false)
    private String image;
    @Column(name = "image_qr")
    private String imageQr;
    private Integer age;
    private String gender;

    public UserEntity(String email, String phone, String username, String password, String role, String status, Integer age, String gender) {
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
