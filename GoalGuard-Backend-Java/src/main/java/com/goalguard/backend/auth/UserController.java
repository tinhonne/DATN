package com.goalguard.backend.auth;

import com.fasterxml.jackson.databind.node.TextNode;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
class UserController {
    private final JdbcTemplate jdbc;
    private final AccountQueries accounts;

    UserController(JdbcTemplate jdbc, AccountQueries accounts) {
        this.jdbc = jdbc;
        this.accounts = accounts;
    }

    @PostMapping("/search")
    ResponseEntity<?> listUsers(@RequestParam(defaultValue = "1") long page,
                                @RequestParam(defaultValue = "10000") int limit) {
        if (page < 1 || limit < 1 || page - 1 > Long.MAX_VALUE / limit) {
            return ResponseEntity.badRequest().body(message("Invalid pagination"));
        }
        long offset = (page - 1) * limit;
        var users = jdbc.queryForList("SELECT " + AccountQueries.USER_COLUMNS + " FROM users LIMIT ?, ?",
            offset, limit);
        return ResponseEntity.ok(Map.of("data", users));
    }

    @GetMapping("/searchByEmail")
    Map<String, Object> searchByEmail(@RequestParam(defaultValue = "undefined") String email) {
        var users = jdbc.queryForList("SELECT " + AccountQueries.USER_COLUMNS + " FROM users WHERE email LIKE ?",
            "%" + email + "%");
        return Map.of("data", users);
    }

    @GetMapping("/profile")
    ResponseEntity<?> profile(@RequestAttribute(LegacyToken.ATTRIBUTE) LegacyToken.Claims claims) {
        var user = findUser(claims.userId());
        if (user == null) {
            return notFound();
        }
        return ResponseEntity.ok(Map.of("user", user, "iat", claims.issuedAt(), "exp", claims.expiration()));
    }

    @GetMapping("/profile/{id}")
    ResponseEntity<?> profileById(@PathVariable long id) {
        var user = findUser(id);
        return user == null ? notFound() : ResponseEntity.ok(user);
    }

    @PostMapping
    ResponseEntity<?> create(@RequestBody Map<String, Object> body) {
        String email = (String) body.get("email");
        String phone = (String) body.get("phone");
        String password = (String) body.get("password");
        if (email == null || email.isBlank() || password == null) {
            return ResponseEntity.badRequest().body(message("Email and password are required"));
        }
        if (accounts.exists("SELECT id FROM users WHERE email = ?", email)) {
            return text(200, "User with this email already exists");
        }
        if (phone != null && accounts.exists("SELECT id FROM users WHERE phone = ?", phone)) {
            return text(200, "User with this phone number already exists");
        }
        try {
            long id = accounts.insert("""
                INSERT INTO users (email, phone, username, password, role, status, age, gender)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, email, phone, body.get("username"), PasswordReset.PASSWORDS.encode(password),
                body.get("role"), body.get("status"), body.get("age"), body.get("gender"));
            Map<String, Object> user = new LinkedHashMap<>();
            user.put("id", id);
            for (String field : List.of("email", "phone", "username", "role", "status", "age", "gender")) {
                user.put(field, body.get(field));
            }
            return ResponseEntity.ok(user);
        } catch (DuplicateKeyException exception) {
            return text(200, "User with this email already exists");
        }
    }

    @PutMapping("/{id}")
    ResponseEntity<?> update(@PathVariable long id, @RequestBody Map<String, Object> body) {
        String email = (String) body.get("email");
        String password = (String) body.get("password");
        if (email == null || email.isBlank()) {
            return ResponseEntity.badRequest().body(message("Email is required"));
        }
        if (accounts.exists("SELECT id FROM users WHERE email = ? AND id <> ?", email, id)) {
            return ResponseEntity.badRequest().body(message("Email already exists"));
        }
        String hash = password == null || password.isEmpty() ? null : PasswordReset.PASSWORDS.encode(password);
        try {
            int updated = jdbc.update("""
                UPDATE users SET username = ?, email = ?, password = COALESCE(?, password), role = ?,
                    phone = ?, status = ?, image_qr = ?, age = ?, gender = ?
                WHERE id = ?
                """, body.get("username"), email, hash, body.get("role"), body.get("phone"),
                body.get("status"), body.get("image_qr"), body.get("age"), body.get("gender"), id);
            return updated == 0 ? notFound() : text(200, "Update success");
        } catch (DuplicateKeyException exception) {
            return ResponseEntity.badRequest().body(message("Email already exists"));
        }
    }

    @PutMapping("/updateProfile/{id}")
    ResponseEntity<?> updateProfile(@PathVariable long id, @RequestBody Map<String, Object> body) {
        List<String> fields = new ArrayList<>();
        List<Object> values = new ArrayList<>();
        for (String field : List.of("username", "email", "phone", "status", "image_qr", "image", "role", "age", "gender")) {
            Object value = body.get(field);
            if ("age".equals(field) ? body.containsKey(field) : value instanceof String string && !string.isEmpty()) {
                fields.add(field + " = ?");
                values.add(value);
            }
        }
        if (fields.isEmpty()) {
            return ResponseEntity.badRequest().body(message("No fields to update"));
        }
        values.add(id);
        try {
            int updated = jdbc.update("UPDATE users SET " + String.join(", ", fields) + " WHERE id = ?",
                values.toArray());
            return updated == 0 ? notFound() : text(200, "Profile updated successfully");
        } catch (DuplicateKeyException exception) {
            return ResponseEntity.badRequest().body(message("Email already exists"));
        }
    }

    @PutMapping("/changePassword/{id}")
    ResponseEntity<?> changePassword(@PathVariable long id, @RequestBody ChangePassword request) {
        var row = accounts.first("SELECT password FROM users WHERE id = ?", id);
        if (row.isEmpty()) {
            return ResponseEntity.ok(message("User not found"));
        }
        String currentHash = (String) row.get().get("password");
        if (request.currentPassword() == null || !PasswordReset.PASSWORDS.matches(request.currentPassword(), currentHash)) {
            return ResponseEntity.ok(message("Current password is incorrect"));
        }
        if (request.newPassword() == null) {
            return ResponseEntity.badRequest().body(message("New password is required"));
        }
        int changed = jdbc.update("UPDATE users SET password = ? WHERE id = ? AND password = ?",
            PasswordReset.PASSWORDS.encode(request.newPassword()), id, currentHash);
        return changed == 0
            ? ResponseEntity.ok(message("Current password is incorrect"))
            : text(200, "Password changed successfully");
    }

    @DeleteMapping("/{id}")
    ResponseEntity<?> delete(@PathVariable long id) {
        return jdbc.update("DELETE FROM users WHERE id = ?", id) == 0
            ? text(404, "User not found")
            : text(200, "Delete success");
    }

    private Map<String, Object> findUser(long id) {
        return accounts.first("SELECT " + AccountQueries.USER_COLUMNS + " FROM users WHERE id = ?", id).orElse(null);
    }

    private static ResponseEntity<?> notFound() {
        return ResponseEntity.status(404).body(message("User not found"));
    }

    private static Map<String, String> message(String text) {
        return Map.of("message", text);
    }

    private static ResponseEntity<TextNode> text(int status, String text) {
        return ResponseEntity.status(status).body(TextNode.valueOf(text));
    }

    record ChangePassword(String currentPassword, String newPassword) {
    }
}
