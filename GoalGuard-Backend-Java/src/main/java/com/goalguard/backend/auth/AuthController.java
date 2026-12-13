package com.goalguard.backend.auth;

import com.fasterxml.jackson.databind.node.TextNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
class AuthController {
    private static final Logger LOG = LoggerFactory.getLogger(AuthController.class);
    private final AccountQueries accounts;
    private final JdbcTemplate jdbc;
    private final LegacyToken tokens;
    private final PasswordReset passwordReset;
    private final AccountMail mail;

    AuthController(AccountQueries accounts, JdbcTemplate jdbc, LegacyToken tokens,
                   PasswordReset passwordReset, AccountMail mail) {
        this.accounts = accounts;
        this.jdbc = jdbc;
        this.tokens = tokens;
        this.passwordReset = passwordReset;
        this.mail = mail;
    }

    @PostMapping("/register")
    ResponseEntity<?> register(@RequestBody Map<String, Object> body) {
        Object email = body.get("email");
        String password = (String) body.get("password");
        Object role = body.get("role");
        if (email == null || password == null || !("isClient".equals(role) || "isSeller".equals(role))) {
            return ResponseEntity.badRequest().body(TextNode.valueOf("Register fails"));
        }
        if (accounts.exists("SELECT id FROM users WHERE email = ?", email)) {
            return ResponseEntity.ok(TextNode.valueOf("Email is exist"));
        }
        try {
            long id = accounts.insert("""
                INSERT INTO users (username, email, password, phone, role, status)
                VALUES (?, ?, ?, ?, ?, ?)
                """, body.get("username"), email, PasswordReset.PASSWORDS.encode(password),
                body.get("phone"), role, "noactive");
            Map<String, Object> user = new LinkedHashMap<>();
            user.put("id", id);
            for (String field : new String[]{"username", "email", "phone", "role"}) {
                user.put(field, body.get(field));
            }
            user.put("status", "noactive");
            return ResponseEntity.ok(user);
        } catch (DuplicateKeyException exception) {
            return ResponseEntity.ok(TextNode.valueOf("Email is exist"));
        } catch (DataAccessException exception) {
            LOG.warn("User registration failed");
            return ResponseEntity.internalServerError().body(TextNode.valueOf("Register fails"));
        }
    }

    @PostMapping("/login")
    ResponseEntity<?> login(@RequestBody Login request) {
        var row = accounts.first("SELECT * FROM users WHERE email = ?", request.email());
        if (row.isEmpty()) {
            return ResponseEntity.ok(status("Unregistered account!", false));
        }
        if (request.password() == null
            || !PasswordReset.PASSWORDS.matches(request.password(), (String) row.get().get("password"))) {
            return ResponseEntity.badRequest().body(status("Wrong password!", false));
        }
        Map<String, Object> user = AccountQueries.withoutPassword(row.get());
        String token = tokens.issue(user);
        return ResponseEntity.ok().header(HttpHeaders.AUTHORIZATION, token)
            .body(Map.of("user", user, "token", token, "status", true));
    }

    @PostMapping("/forgot-password")
    ResponseEntity<?> forgotPassword(@RequestBody Email request) {
        var row = accounts.first("SELECT id, email, role FROM users WHERE email = ?", request.email());
        if (row.isEmpty()) {
            return ResponseEntity.badRequest().body(status("Unregistered account!", false));
        }
        Map<String, Object> user = row.get();
        String token = passwordReset.createToken(((Number) user.get("id")).longValue());
        try {
            mail.resetLink((String) user.get("email"), (String) user.get("role"), token);
        } catch (MailException | IllegalStateException exception) {
            LOG.warn("Password reset email could not be sent");
            passwordReset.removeToken(token);
            return ResponseEntity.internalServerError().body(status("Failed to send reset email!", false));
        }
        return ResponseEntity.ok(status("Reset email sent!", true));
    }

    @PostMapping("/reset-password")
    ResponseEntity<?> resetPassword(@RequestBody Reset request) {
        if (request.token() == null || request.newPassword() == null
            || !passwordReset.consumeToken(request.token(), request.newPassword())) {
            return ResponseEntity.badRequest().body(status("Invalid or expired token!", false));
        }
        return ResponseEntity.ok(status("Password reset successful!", true));
    }

    @PostMapping("/notifications")
    ResponseEntity<?> notify(@RequestBody Notification request) {
        var recipients = jdbc.queryForList("SELECT email FROM users WHERE role = ?", String.class, request.role());
        jdbc.update("INSERT INTO notifications (title, content) VALUES (?, ?)", request.title(), request.content());
        for (String recipient : recipients) {
            try {
                mail.send(recipient, request.title(), request.content());
            } catch (MailException | IllegalStateException exception) {
                LOG.warn("Could not deliver a role notification by email");
            }
        }
        return ResponseEntity.status(201)
            .body(status("Notification created and sent to residents successfully", true));
    }

    private static Map<String, Object> status(String message, boolean successful) {
        return Map.of("message", message, "status", successful);
    }

    record Login(String email, String password) {
    }

    record Email(String email) {
    }

    record Reset(String token, String newPassword) {
    }

    record Notification(String title, String content, String role) {
    }
}
