package com.goalguard.backend.content;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
class NotificationService {
    private static final Logger LOG = LoggerFactory.getLogger(NotificationService.class);
    private final NotificationRepository notifications;
    private final ObjectProvider<JavaMailSender> mailProvider;
    private final String from;

    NotificationService(NotificationRepository notifications, ObjectProvider<JavaMailSender> mailProvider,
                        @Value("${GOALGUARD_MAIL_FROM:}") String from) {
        this.notifications = notifications;
        this.mailProvider = mailProvider;
        this.from = from;
    }

    List<NotificationDto.Response> list() {
        return notifications.findAll().stream().map(NotificationDto.Response::from).toList();
    }

    List<NotificationDto.Response> byRole(String role) {
        return notifications.findByRole(role).stream().map(NotificationDto.Response::from).toList();
    }

    NotificationDto.Created create(NotificationDto.Request body) {
        save(body, body.role());
        send(body, notifications.findRecipientEmails(body.role()));
        return success();
    }

    NotificationDto.Created createByEmail(NotificationDto.Request body) {
        save(body, null);
        send(body, body.emails() == null ? List.of() : body.emails());
        return success();
    }

    private void save(NotificationDto.Request body, String role) {
        var notification = new NotificationEntity();
        notification.title = body.title();
        notification.content = body.content();
        notification.role = role;
        notifications.save(notification);
    }

    private void send(NotificationDto.Request body, List<String> recipients) {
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

    private NotificationDto.Created success() {
        return new NotificationDto.Created("Notification created and sent to residents successfully", true);
    }
}
