package com.goalguard.backend.content;

import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
class NotificationController {
    private static final Logger LOG = LoggerFactory.getLogger(NotificationController.class);
    private final JdbcTemplate jdbc;
    private final ObjectProvider<JavaMailSender> mailProvider;
    private final String from;

    NotificationController(JdbcTemplate jdbc, ObjectProvider<JavaMailSender> mailProvider,
                           @Value("${GOALGUARD_MAIL_FROM:}") String from) {
        this.jdbc = jdbc;
        this.mailProvider = mailProvider;
        this.from = from;
    }

    @GetMapping
    List<Map<String, Object>> list() {
        return jdbc.queryForList("SELECT * FROM notifications");
    }

    @GetMapping("/{role}")
    List<Map<String, Object>> byRole(@PathVariable String role) {
        return jdbc.queryForList("SELECT * FROM notifications WHERE role = ?", role);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> create(@RequestBody NotificationRequest body) {
        jdbc.update("INSERT INTO notifications (title, content, role) VALUES (?, ?, ?)",
            body.title(), body.content(), body.role());
        send(body, jdbc.queryForList("SELECT email FROM users WHERE role = ?", String.class, body.role()));
        return success();
    }

    @PostMapping("/createNotificationByEmail")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> createByEmail(@RequestBody NotificationRequest body) {
        jdbc.update("INSERT INTO notifications (title, content) VALUES (?, ?)", body.title(), body.content());
        send(body, body.emails() == null ? List.of() : body.emails());
        return success();
    }

    private void send(NotificationRequest body, List<String> recipients) {
        JavaMailSender sender = mailProvider.getIfAvailable();
        if (sender == null || from.isBlank()) {
            if (!recipients.isEmpty()) {
                LOG.warn("SMTP is unavailable for notification delivery");
            }
            return;
        }

        for (String recipient : recipients) {
            if (recipient == null || recipient.isBlank()) {
                continue;
            }

            var mail = new SimpleMailMessage();
            mail.setFrom(from);
            mail.setTo(recipient);
            mail.setSubject(body.title());
            mail.setText(body.content());
            try {
                sender.send(mail);
            } catch (MailException exception) {
                LOG.warn("Notification delivery failed ({})", exception.getClass().getSimpleName());
            }
        }
    }

    private Map<String, Object> success() {
        return Map.of("message", "Notification created and sent to residents successfully", "status", true);
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<Map<String, String>> databaseError() {
        return ResponseEntity.internalServerError().body(Map.of("message", "Internal Server Error"));
    }

    record NotificationRequest(String title, String content, String role, List<String> emails) {}
}
