package com.goalguard.backend.entity.auth;

import com.goalguard.backend.base.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.sql.Timestamp;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "password_reset_tokens")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PasswordResetTokenEntity extends BaseEntity<Long> {
    @Column(name = "user_id")
    private Long userId;
    @Getter(AccessLevel.NONE)
    private String token;
    @Column(name = "expires_at")
    private Timestamp expiresAt;
    @Column(name = "created_at", insertable = false, updatable = false)
    private Timestamp createdAt;

    public PasswordResetTokenEntity(Long userId, String token, Timestamp expiresAt) {
        this.userId = userId;
        this.token = token;
        this.expiresAt = expiresAt;
    }
}
