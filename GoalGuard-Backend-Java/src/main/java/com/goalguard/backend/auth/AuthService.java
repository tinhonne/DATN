package com.goalguard.backend.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

import static com.goalguard.backend.auth.AccountDtos.*;

@Service
class AuthService {
    private static final Logger LOG = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository users;
    private final LegacyToken tokens;
    private final PasswordReset passwordReset;
    private final AccountMail mail;

    AuthService(UserRepository users, LegacyToken tokens, PasswordReset passwordReset, AccountMail mail) {
        this.users = users;
        this.tokens = tokens;
        this.passwordReset = passwordReset;
        this.mail = mail;
    }

    AccountResponse register(Register request) {
        String role = request.role();
        if (request.email() == null || request.password() == null || !("isClient".equals(role) || "isSeller".equals(role))) {
            return AccountResponse.text(400, "Register fails");
        }
        if (users.existsByEmail(request.email())) {
            return AccountResponse.text(200, "Email is exist");
        }
        try {
            UserEntity user = users.saveAndFlush(new UserEntity(request.email(), request.phone(), request.username(),
                PasswordReset.PASSWORDS.encode(request.password()), role, "noactive", null, null));
            return AccountResponse.withBody(200,
                new RegisteredUser(user.id, user.username, user.email, user.phone, user.role, user.status));
        } catch (DataAccessException exception) {
            if (AccountConstraint.isDuplicateKey(exception)) {
                return AccountResponse.text(200, "Email is exist");
            }
            LOG.warn("User registration failed");
            return AccountResponse.text(500, "Register fails");
        }
    }

    AccountResponse login(Login request) {
        var found = findByEmail(request.email());
        if (found.isEmpty()) {
            return status(200, "Unregistered account!", false);
        }
        UserEntity account = found.get();
        if (request.password() == null || !PasswordReset.PASSWORDS.matches(request.password(), account.password)) {
            return status(400, "Wrong password!", false);
        }
        UserView user = UserView.from(account);
        String token = tokens.issue(user);
        return new AccountResponse(200, new LoginResponse(user, token, true), token);
    }

    AccountResponse forgotPassword(Email request) {
        var found = findByEmail(request.email());
        if (found.isEmpty()) {
            return status(400, "Unregistered account!", false);
        }
        UserEntity user = found.get();
        String token = passwordReset.createToken(user.id);
        try {
            mail.resetLink(user.email, user.role, token);
        } catch (MailException | IllegalStateException exception) {
            LOG.warn("Password reset email could not be sent");
            passwordReset.removeToken(token);
            return status(500, "Failed to send reset email!", false);
        }
        return status(200, "Reset email sent!", true);
    }

    AccountResponse resetPassword(Reset request) {
        if (request.token() == null || request.newPassword() == null
            || !passwordReset.consumeToken(request.token(), request.newPassword())) {
            return status(400, "Invalid or expired token!", false);
        }
        return status(200, "Password reset successful!", true);
    }

    AccountResponse notify(Notification request) {
        var recipients = request.role() == null ? List.<String>of() : users.findEmailByRole(request.role());
        users.insertNotification(request.title(), request.content());
        for (String recipient : recipients) {
            try {
                mail.send(recipient, request.title(), request.content());
            } catch (MailException | IllegalStateException exception) {
                LOG.warn("Could not deliver a role notification by email");
            }
        }
        return status(201, "Notification created and sent to residents successfully", true);
    }

    private Optional<UserEntity> findByEmail(String email) {
        return email == null ? Optional.empty() : users.findFirstByEmail(email);
    }

    private static AccountResponse status(int status, String message, boolean successful) {
        return AccountResponse.withBody(status, new Status(message, successful));
    }
}
