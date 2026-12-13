package com.goalguard.backend.auth;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.goalguard.backend.auth.AccountDtos.*;

@Service
class UserService {
    private final UserRepository users;

    UserService(UserRepository users) {
        this.users = users;
    }

    AccountResponse listUsers(long page, int limit) {
        if (page < 1 || limit < 1 || page - 1 > Long.MAX_VALUE / limit) {
            return AccountResponse.message(400, "Invalid pagination");
        }
        long offset = (page - 1) * limit;
        return AccountResponse.withBody(200, views(users.page(offset, limit)));
    }

    Data<List<UserView>> searchByEmail(String email) {
        return views(users.searchEmail("%" + email + "%"));
    }

    AccountResponse profile(LegacyToken.Claims claims) {
        return users.findById(claims.userId())
            .map(UserView::from)
            .map(user -> AccountResponse.withBody(200, new Profile(user, claims.issuedAt(), claims.expiration())))
            .orElseGet(UserService::notFound);
    }

    AccountResponse profileById(long id) {
        return users.findById(id)
            .map(UserView::from)
            .map(user -> AccountResponse.withBody(200, user))
            .orElseGet(UserService::notFound);
    }

    AccountResponse create(UserWrite request) {
        String email = request.email();
        String phone = request.phone();
        if (email == null || email.isBlank() || request.password() == null) {
            return AccountResponse.message(400, "Email and password are required");
        }
        if (users.existsByEmail(email)) {
            return AccountResponse.text(200, "User with this email already exists");
        }
        if (phone != null && users.existsByPhone(phone)) {
            return AccountResponse.text(200, "User with this phone number already exists");
        }
        try {
            var user = users.saveAndFlush(new UserEntity(email, phone, request.username(),
                PasswordReset.PASSWORDS.encode(request.password()), request.role(), request.status(), request.age(),
                request.gender()));
            return AccountResponse.withBody(200,
                new CreatedUser(user.id, user.email, user.phone, user.username, user.role, user.status,
                    user.age, user.gender));
        } catch (DataIntegrityViolationException exception) {
            if (AccountConstraint.isDuplicateKey(exception)) {
                return AccountResponse.text(200, "User with this email already exists");
            }
            throw exception;
        }
    }

    AccountResponse update(long id, UserWrite request) {
        String email = request.email();
        if (email == null || email.isBlank()) {
            return AccountResponse.message(400, "Email is required");
        }
        if (users.existsByEmailAndIdNot(email, id)) {
            return AccountResponse.message(400, "Email already exists");
        }
        String password = request.password();
        String hash = password == null || password.isEmpty() ? null : PasswordReset.PASSWORDS.encode(password);
        try {
            int updated = users.replace(id, request.username(), email, hash, request.role(), request.phone(),
                request.status(), request.imageQr(), request.age(), request.gender());
            return updated == 0 ? notFound() : AccountResponse.text(200, "Update success");
        } catch (DataIntegrityViolationException exception) {
            return duplicateEmailOrRethrow(exception);
        }
    }

    AccountResponse updateProfile(long id, ProfileUpdate request) {
        if (!request.hasChanges()) {
            return AccountResponse.message(400, "No fields to update");
        }
        try {
            int updated = users.changeProfile(id, request.username(), request.email(), request.phone(),
                request.status(), request.imageQr(), request.image(), request.role(), request.hasAge(), request.age(),
                request.gender());
            return updated == 0 ? notFound() : AccountResponse.text(200, "Profile updated successfully");
        } catch (DataIntegrityViolationException exception) {
            return duplicateEmailOrRethrow(exception);
        }
    }

    AccountResponse changePassword(long id, ChangePassword request) {
        var found = users.findById(id);
        if (found.isEmpty()) {
            return AccountResponse.message(200, "User not found");
        }
        String currentHash = found.get().password;
        if (request.currentPassword() == null || !PasswordReset.PASSWORDS.matches(request.currentPassword(), currentHash)) {
            return AccountResponse.message(200, "Current password is incorrect");
        }
        if (request.newPassword() == null) {
            return AccountResponse.message(400, "New password is required");
        }
        int changed = users.changePassword(id, currentHash, PasswordReset.PASSWORDS.encode(request.newPassword()));
        return changed == 0
            ? AccountResponse.message(200, "Current password is incorrect")
            : AccountResponse.text(200, "Password changed successfully");
    }

    AccountResponse delete(long id) {
        return users.deleteUser(id) == 0
            ? AccountResponse.text(404, "User not found")
            : AccountResponse.text(200, "Delete success");
    }

    private static Data<List<UserView>> views(List<UserEntity> entities) {
        return new Data<>(entities.stream().map(UserView::from).toList());
    }

    private static AccountResponse notFound() {
        return AccountResponse.message(404, "User not found");
    }

    private static AccountResponse duplicateEmailOrRethrow(DataIntegrityViolationException exception) {
        if (AccountConstraint.isDuplicateKey(exception)) {
            return AccountResponse.message(400, "Email already exists");
        }
        throw exception;
    }
}
