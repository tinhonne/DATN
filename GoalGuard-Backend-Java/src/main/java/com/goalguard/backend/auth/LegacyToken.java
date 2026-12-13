package com.goalguard.backend.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

@Component
public class LegacyToken {
    public static final String ATTRIBUTE = "goalguard.auth.claims";
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();
    private static final Duration LIFETIME = Duration.ofDays(30);
    private final ObjectMapper json;
    private final byte[] secret;

    LegacyToken(ObjectMapper json, @Value("${GOALGUARD_JWT_SECRET:}") String secret) {
        this.json = json;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    public String issue(Object user) {
        Instant now = Instant.now();
        try {
            String header = ENCODER.encodeToString(json.writeValueAsBytes(Map.of("alg", "HS256", "typ", "JWT")));
            String payload = ENCODER.encodeToString(json.writeValueAsBytes(Map.of(
                "user", user, "iat", now.getEpochSecond(), "exp", now.plus(LIFETIME).getEpochSecond())));
            String body = header + "." + payload;
            return body + "." + ENCODER.encodeToString(sign(body));
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to issue access token", exception);
        }
    }

    public Claims parse(String authorization) {
        if (authorization == null || authorization.isBlank()) {
            throw new IllegalArgumentException("Access token is required");
        }
        String token = authorization.startsWith("Bearer ") ? authorization.substring(7) : authorization;
        try {
            String[] parts = token.split("\\.", -1);
            if (parts.length != 3) {
                throw new IllegalArgumentException("Invalid token");
            }
            JsonNode header = json.readTree(DECODER.decode(parts[0]));
            if (!"HS256".equals(header.path("alg").asText())
                || !MessageDigest.isEqual(sign(parts[0] + "." + parts[1]), DECODER.decode(parts[2]))) {
                throw new IllegalArgumentException("Invalid token");
            }
            JsonNode data = json.readTree(DECODER.decode(parts[1]));
            long expiration = data.path("exp").asLong();
            long userId = data.path("user").path("id").asLong();
            if (expiration <= Instant.now().getEpochSecond() || userId <= 0) {
                throw new IllegalArgumentException("Invalid token");
            }
            return new Claims(userId, data.path("iat").asLong(), expiration);
        } catch (Exception exception) {
            throw new IllegalArgumentException("Invalid token", exception);
        }
    }

    private byte[] sign(String body) throws GeneralSecurityException {
        if (secret.length == 0) {
            throw new IllegalStateException("Set GOALGUARD_JWT_SECRET before using authentication");
        }
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret, "HmacSHA256"));
        return mac.doFinal(body.getBytes(StandardCharsets.UTF_8));
    }

    public record Claims(long userId, long issuedAt, long expiration) {
    }
}
