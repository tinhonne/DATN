package com.goalguard.backend.repository.auth;

import com.goalguard.backend.entity.auth.PasswordResetTokenEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetTokenEntity, Long> {
    @Query(value = """
        SELECT * FROM password_reset_tokens
        WHERE token = :token AND expires_at > CURRENT_TIMESTAMP FOR UPDATE
        """, nativeQuery = true)
    List<PasswordResetTokenEntity> findUnexpiredForUpdate(@Param("token") String token);

    @Modifying
    @Transactional
    @Query("DELETE FROM PasswordResetTokenEntity t WHERE t.token = :token")
    int deleteToken(@Param("token") String token);
}
