package com.goalguard.backend.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LegacyTokenTest {
    private final LegacyToken tokens = new LegacyToken(new ObjectMapper(), "test-key-for-authentication");

    @Test
    void parsesTheTokenWithBothSupportedHeaderFormats() {
        String token = tokens.issue(Map.of("id", 42L, "role", "isClient"));
        var claims = tokens.parse(token);

        assertEquals(42L, claims.userId());
        assertEquals(Duration.ofDays(30).toSeconds(), claims.expiration() - claims.issuedAt());
        assertEquals(claims, tokens.parse("Bearer " + token));
    }

    @Test
    void rejectsTokensSignedWithAnotherKey() {
        String token = tokens.issue(Map.of("id", 42L));
        var other = new LegacyToken(new ObjectMapper(), "another-test-key");

        assertThrows(IllegalArgumentException.class, () -> other.parse(token));
    }

    @Test
    void rejectsIncompleteTokens() {
        assertThrows(IllegalArgumentException.class, () -> tokens.parse("not-a-jwt"));
    }
}
