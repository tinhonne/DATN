package com.goalguard.backend.service.impl.content;

import com.goalguard.backend.dto.request.content.NotificationRequest;
import com.goalguard.backend.dto.response.content.NotificationCreatedResponse;
import com.goalguard.backend.dto.response.content.NotificationResponse;
import com.goalguard.backend.entity.content.NotificationEntity;
import com.goalguard.backend.repository.content.NotificationRepository;
import com.goalguard.backend.service.content.NotificationService;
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
public class NotificationServiceImpl implements NotificationService {
    private static final Logger LOG = LoggerFactory.getLogger(NotificationService.class);
    private final NotificationRepository notifications;
    private final ObjectProvider<JavaMailSender> mailProvider;
    private final String from;

    public NotificationServiceImpl(NotificationRepository notifications, ObjectProvider<JavaMailSender> mailProvider,
                        @Value("${GOALGUARD_MAIL_FROM:}") String from) {
        this.notifications = notifications;
        this.mailProvider = mailProvider;
        this.from = from;
    }

    @Override
    public List<NotificationResponse> list() {
        return notifications.findAll().stream().map(NotificationServiceImpl::toResponse).toList();
    }

    @Override
    public List<NotificationResponse> byRole(String role) {
        return notifications.findByRole(role).stream().map(NotificationServiceImpl::toResponse).toList();
    }

    @Override
    public NotificationCreatedResponse create(NotificationRequest body) {
        save(body, body.role());
        send(body, notifications.findRecipientEmails(body.role()));
        return success();
    }

    @Override
    public NotificationCreatedResponse createByEmail(NotificationRequest body) {
        save(body, null);
        send(body, body.emails() == null ? List.of() : body.emails());
        return success();
    }

    private void save(NotificationRequest body, String role) {
        var notification = new NotificationEntity();
        notification.setTitle(body.title());
        notification.setContent(body.content());
        notification.setRole(role);
        notifications.save(notification);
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

    private NotificationCreatedResponse success() {
        return new NotificationCreatedResponse("Notification created and sent to residents successfully", true);
    }

    private static NotificationResponse toResponse(NotificationEntity notification) {
        return new NotificationResponse(notification.getId(), notification.getTitle(), notification.getContent(),
            notification.getCreatedAt(), notification.getUpdatedAt(), notification.getRole());
    }
}
