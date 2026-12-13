package com.goalguard.backend.entity.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.sql.Timestamp;

@Entity
@Table(name = "password_reset_tokens")
public class PasswordResetTokenEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "user_id")
    private Long userId;
    private String token;
    @Column(name = "expires_at")
    private Timestamp expiresAt;
    @Column(name = "created_at", insertable = false, updatable = false)
    private Timestamp createdAt;

    protected PasswordResetTokenEntity() {
    }

    public PasswordResetTokenEntity(Long userId, String token, Timestamp expiresAt) {
        this.userId = userId;
        this.token = token;
        this.expiresAt = expiresAt;
    }

    public Long getUserId() {
        return userId;
    }
}
