package com.goalguard.backend.service.impl.auth;

import com.goalguard.backend.auth.AccountPrincipal;
import com.goalguard.backend.auth.AccountRole;
import com.goalguard.backend.auth.LegacyToken;
import com.goalguard.backend.dto.request.auth.ChangePasswordRequest;
import com.goalguard.backend.dto.request.auth.CreateUserRequest;
import com.goalguard.backend.dto.request.auth.ProfileUpdateRequest;
import com.goalguard.backend.dto.request.auth.UpdateUserRequest;
import com.goalguard.backend.dto.response.auth.AccountDataResponse;
import com.goalguard.backend.dto.response.auth.AccountResponse;
import com.goalguard.backend.dto.response.auth.CreatedUserResponse;
import com.goalguard.backend.dto.response.auth.UserProfileResponse;
import com.goalguard.backend.dto.response.auth.UserResponse;
import com.goalguard.backend.entity.auth.UserEntity;
import com.goalguard.backend.repository.auth.UserRepository;
import com.goalguard.backend.service.auth.UserService;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
class UserServiceImpl implements UserService {
    private final UserRepository users;

    UserServiceImpl(UserRepository users) {
        this.users = users;
    }

    @Override
    public AccountResponse listUsers(long page, int limit) {
        if (page < 1 || limit < 1 || page - 1 > Long.MAX_VALUE / limit) {
            return AccountResponse.message(400, "Invalid pagination");
        }
        long offset = (page - 1) * limit;
        return AccountResponse.withBody(200, views(users.page(offset, limit)));
    }

    @Override
    public AccountDataResponse<List<UserResponse>> searchByEmail(String email) {
        return views(users.searchEmail("%" + email + "%"));
    }

    @Override
    public AccountResponse profile(LegacyToken.Claims claims) {
        return users.findById(claims.userId())
            .map(AccountMapper::toUserResponse)
            .map(user -> AccountResponse.withBody(200, new UserProfileResponse(user, claims.issuedAt(), claims.expiration())))
            .orElseGet(UserServiceImpl::notFound);
    }

    @Override
    public AccountResponse profileById(long id) {
        return users.findById(id)
            .map(AccountMapper::toUserResponse)
            .map(user -> AccountResponse.withBody(200, user))
            .orElseGet(UserServiceImpl::notFound);
    }

    @Override
    public AccountResponse create(CreateUserRequest request) {
        if (AccountRole.fromCode(request.role()).isEmpty()) {
            return AccountResponse.message(400, "Invalid account role");
        }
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
                new CreatedUserResponse(user.getId(), user.getEmail(), user.getPhone(), user.getUsername(), user.getRole(), user.getStatus(),
                    user.getAge(), user.getGender()));
        } catch (DataIntegrityViolationException exception) {
            if (AccountConstraint.isDuplicateKey(exception)) {
                return AccountResponse.text(200, "User with this email already exists");
            }
            throw exception;
        }
    }

    @Override
    public AccountResponse update(long id, UpdateUserRequest request) {
        if (AccountRole.fromCode(request.role()).isEmpty()) {
            return AccountResponse.message(400, "Invalid account role");
        }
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

    @Override
    public AccountResponse updateProfile(long id, ProfileUpdateRequest request, AccountPrincipal actor) {
        if ((request.status() != null || request.role() != null) && !actor.isAdmin()) {
            return AccountResponse.message(403, "Only an administrator can change role or status");
        }
        if (request.role() != null && AccountRole.fromCode(request.role()).isEmpty()) {
            return AccountResponse.message(400, "Invalid account role");
        }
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

    @Override
    public AccountResponse changePassword(long id, ChangePasswordRequest request) {
        var found = users.findById(id);
        if (found.isEmpty()) {
            return AccountResponse.message(200, "User not found");
        }
        String currentHash = found.get().getPassword();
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

    @Override
    public AccountResponse delete(long id) {
        return users.deleteUser(id) == 0
            ? AccountResponse.text(404, "User not found")
            : AccountResponse.text(200, "Delete success");
    }

    private static AccountDataResponse<List<UserResponse>> views(List<UserEntity> entities) {
        return new AccountDataResponse<>(entities.stream().map(AccountMapper::toUserResponse).toList());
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
