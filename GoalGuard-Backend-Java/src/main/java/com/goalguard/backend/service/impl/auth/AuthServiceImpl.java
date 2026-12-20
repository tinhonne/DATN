package com.goalguard.backend.service.impl.auth;

import com.goalguard.backend.exception.AppException;
import com.goalguard.backend.exception.error.AuthenticationError;
import com.goalguard.backend.exception.error.CommonError;
import com.goalguard.backend.exception.error.UserError;
import com.goalguard.backend.auth.AppRole;
import com.goalguard.backend.service.auth.AuthService;
import com.goalguard.backend.dto.request.auth.RegisterRequest;
import com.goalguard.backend.dto.request.auth.LoginRequest;
import com.goalguard.backend.dto.request.auth.ForgotPasswordRequest;
import com.goalguard.backend.dto.request.auth.ResetPasswordRequest;
import com.goalguard.backend.dto.request.auth.SendNotificationRequest;
import com.goalguard.backend.dto.response.auth.RegisteredUserResponse;
import com.goalguard.backend.dto.response.auth.LoginResponse;
import com.goalguard.backend.dto.response.auth.AccountStatusResponse;
import com.goalguard.backend.dto.response.auth.UserResponse;
import com.goalguard.backend.dto.response.auth.AccountResponse;
import com.goalguard.backend.repository.auth.UserRepository;
import com.goalguard.backend.entity.auth.UserEntity;
import com.goalguard.backend.auth.LegacyToken;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
class AuthServiceImpl implements AuthService {
    private static final Logger LOG = LoggerFactory.getLogger(AuthServiceImpl.class);

    private final UserRepository users;
    private final LegacyToken tokens;
    private final PasswordReset passwordReset;
    private final AccountMail mail;

    AuthServiceImpl(UserRepository users, LegacyToken tokens, PasswordReset passwordReset, AccountMail mail) {
        this.users = users;
        this.tokens = tokens;
        this.passwordReset = passwordReset;
        this.mail = mail;
    }

    @Override
    public AccountResponse register(RegisterRequest request) {
        String role = request.role();
        AppRole accountRole = AppRole.fromCode(role).orElse(null);
        if (request.email() == null || request.password() == null
            || (accountRole != AppRole.CLIENT && accountRole != AppRole.SELLER)) {
            throw new AppException(CommonError.INVALID_INPUT);
        }
        if (users.existsByEmail(request.email())) {
            throw new AppException(UserError.EMAIL_EXISTED);
        }
        try {
            UserEntity user = users.saveAndFlush(new UserEntity(request.email(), request.phone(), request.username(),
                PasswordReset.PASSWORDS.encode(request.password()), role, "noactive", null, null));
            return AccountResponse.withBody(200,
                new RegisteredUserResponse(user.getId(), user.getUsername(), user.getEmail(), user.getPhone(), user.getRole(), user.getStatus()));
        } catch (DataAccessException exception) {
            throw AccountConstraint.translate(exception);
        }
    }

    @Override
    public AccountResponse login(LoginRequest request) {
        var found = findByEmail(request.email());
        if (found.isEmpty()) {
            throw new AppException(AuthenticationError.INVALID_CREDENTIALS);
        }
        UserEntity account = found.get();
        if (request.password() == null || !PasswordReset.PASSWORDS.matches(request.password(), account.getPassword())) {
            throw new AppException(AuthenticationError.INVALID_CREDENTIALS);
        }
        UserResponse user = AccountMapper.toUserResponse(account);
        String token = tokens.issue(user);
        return new AccountResponse(200, new LoginResponse(user, token, true), token);
    }

    @Override
    public AccountResponse forgotPassword(ForgotPasswordRequest request) {
        UserEntity user = findByEmail(request.email())
            .orElseThrow(() -> new AppException(UserError.USER_NOT_FOUND));
        String token = passwordReset.createToken(user.getId());
        try {
            mail.resetLink(user.getEmail(), user.getRole(), token);
        } catch (MailException | IllegalStateException exception) {
            LOG.warn("Password reset email could not be sent");
            passwordReset.removeToken(token);
            throw new AppException(AuthenticationError.RESET_EMAIL_FAILED);
        }
        return status(200, "Reset email sent!", true);
    }

    @Override
    public AccountResponse resetPassword(ResetPasswordRequest request) {
        if (request.token() == null || request.newPassword() == null
            || !passwordReset.consumeToken(request.token(), request.newPassword())) {
            throw new AppException(AuthenticationError.INVALID_RESET_TOKEN);
        }
        return status(200, "Password reset successful!", true);
    }

    @Override
    public AccountResponse notify(SendNotificationRequest request) {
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
        return AccountResponse.withBody(status, new AccountStatusResponse(message, successful));
    }
}
