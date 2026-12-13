package com.goalguard.backend.auth;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.security.SecureRandom;
import java.util.HexFormat;

@Service
class PasswordReset {
    static final BCryptPasswordEncoder PASSWORDS = new BCryptPasswordEncoder(10);
    private final SecureRandom random = new SecureRandom();
    private final JdbcTemplate jdbc;
    private final AccountQueries accounts;

    PasswordReset(JdbcTemplate jdbc, AccountQueries accounts) {
        this.jdbc = jdbc;
        this.accounts = accounts;
    }

    String createToken(long userId) {
        byte[] entropy = new byte[20];
        random.nextBytes(entropy);
        String token = HexFormat.of().formatHex(entropy);
        jdbc.update(
            "INSERT INTO password_reset_tokens (user_id, token, expires_at) VALUES (?, ?, ?)",
            userId, token, Timestamp.from(Instant.now().plus(Duration.ofHours(1))));
        return token;
    }

    void removeToken(String token) {
        jdbc.update("DELETE FROM password_reset_tokens WHERE token = ?", token);
    }

    @Transactional
    public boolean consumeToken(String token, String newPassword) {
        var row = accounts.first("""
            SELECT user_id FROM password_reset_tokens
            WHERE token = ? AND expires_at > CURRENT_TIMESTAMP FOR UPDATE
            """, token);
        if (row.isEmpty()) {
            return false;
        }
        jdbc.update("UPDATE users SET password = ? WHERE id = ?",
            PASSWORDS.encode(newPassword), row.get().get("user_id"));
        removeToken(token);
        return true;
    }
}
