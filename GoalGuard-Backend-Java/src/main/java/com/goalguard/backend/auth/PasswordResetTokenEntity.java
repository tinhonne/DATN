package com.goalguard.backend.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.sql.Timestamp;

@Entity
@Table(name = "password_reset_tokens")
class PasswordResetTokenEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(name = "user_id")
    Long userId;
    String token;
    @Column(name = "expires_at")
    Timestamp expiresAt;
    @Column(name = "created_at", insertable = false, updatable = false)
    Timestamp createdAt;

    protected PasswordResetTokenEntity() {
    }

    PasswordResetTokenEntity(Long userId, String token, Timestamp expiresAt) {
        this.userId = userId;
        this.token = token;
        this.expiresAt = expiresAt;
    }
}
