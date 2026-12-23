package com.goalguard.backend.integration.mail;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class AccountMail {
    private final ObjectProvider<JavaMailSender> mailSender;
    private final String from;
    private final String adminUrl;
    private final String clientUrl;

    public AccountMail(ObjectProvider<JavaMailSender> mailSender,
                @Value("${GOALGUARD_MAIL_FROM:}") String from,
                @Value("${GOALGUARD_RESET_ADMIN_URL:}") String adminUrl,
                @Value("${GOALGUARD_RESET_CLIENT_URL:}") String clientUrl) {
        this.mailSender = mailSender;
        this.from = from;
        this.adminUrl = adminUrl;
        this.clientUrl = clientUrl;
    }

    public void resetLink(String to, String role, String token) {
        String baseUrl = "isAdmin".equals(role) ? adminUrl : clientUrl;
        if (baseUrl.isBlank()) {
            throw new IllegalStateException("Password reset frontend URL is missing");
        }
        String resetUrl = baseUrl.replaceAll("/+$", "") + "/reset-password/" + token;
        send(to, "Reset Password", "To reset your password, click on the following link: " + resetUrl);
    }

    private void send(String to, String subject, String text) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null || from.isBlank()) {
            throw new IllegalStateException("Account email sender is missing");
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        sender.send(message);
    }
}
