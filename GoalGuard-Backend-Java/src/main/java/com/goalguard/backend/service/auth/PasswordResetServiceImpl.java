package com.goalguard.backend.service.auth;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import com.goalguard.backend.auth.PasswordHashing;
import com.goalguard.backend.entity.auth.PasswordResetTokenEntity;
import com.goalguard.backend.repository.auth.PasswordResetTokenRepository;
import com.goalguard.backend.repository.auth.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
class PasswordResetServiceImpl implements PasswordResetService {

    private final SecureRandom random = new SecureRandom();
    private final PasswordResetTokenRepository tokens;
    private final UserRepository users;

    @Override
    public String createToken(long userId) {
        byte[] entropy = new byte[20];
        random.nextBytes(entropy);
        String token = HexFormat.of().formatHex(entropy);
        Timestamp expiresAt = Timestamp.from(Instant.now().plus(Duration.ofHours(1)));
        tokens.save(new PasswordResetTokenEntity(userId, token, expiresAt));
        return token;
    }

    @Override
    public void removeToken(String token) {
        tokens.deleteToken(token);
    }

    @Override
    @Transactional
    public boolean consumeToken(String token, String newPassword) {
        var matches = tokens.findUnexpiredForUpdate(token);
        if (matches.isEmpty()) {
            return false;
        }
        users.resetPassword(matches.get(0).getUserId(), PasswordHashing.encode(newPassword));
        removeToken(token);
        return true;
    }
}
