package com.goalguard.backend.service.impl.auth;

import com.goalguard.backend.entity.auth.PasswordResetTokenEntity;
import com.goalguard.backend.repository.auth.PasswordResetTokenRepository;
import com.goalguard.backend.repository.auth.UserRepository;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;

@Service
class PasswordReset {
    static final BCryptPasswordEncoder PASSWORDS = new BCryptPasswordEncoder(10);

    private final SecureRandom random = new SecureRandom();
    private final PasswordResetTokenRepository tokens;
    private final UserRepository users;

    PasswordReset(PasswordResetTokenRepository tokens, UserRepository users) {
        this.tokens = tokens;
        this.users = users;
    }

    String createToken(long userId) {
        byte[] entropy = new byte[20];
        random.nextBytes(entropy);
        String token = HexFormat.of().formatHex(entropy);
        Timestamp expiresAt = Timestamp.from(Instant.now().plus(Duration.ofHours(1)));
        tokens.save(new PasswordResetTokenEntity(userId, token, expiresAt));
        return token;
    }

    void removeToken(String token) {
        tokens.deleteToken(token);
    }

    @Transactional
    public boolean consumeToken(String token, String newPassword) {
        var matches = tokens.findUnexpiredForUpdate(token);
        if (matches.isEmpty()) {
            return false;
        }
        users.resetPassword(matches.get(0).getUserId(), PASSWORDS.encode(newPassword));
        removeToken(token);
        return true;
    }
}
