package com.goalguard.backend.service.auth;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import com.goalguard.backend.auth.PasswordHashing;
import com.goalguard.backend.constraint.AccountConstraint;
import com.goalguard.backend.mapper.AccountMapper;
import com.goalguard.backend.exception.AppException;
import com.goalguard.backend.exception.error.CommonError;
import com.goalguard.backend.exception.error.UserError;
import com.goalguard.backend.auth.AccountPrincipal;
import com.goalguard.backend.auth.AppRole;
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
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
class UserServiceImpl implements UserService {
    private final UserRepository users;

    @Override
    public AccountResponse listUsers(long page, int limit) {
        if (page < 1 || limit < 1 || page - 1 > Long.MAX_VALUE / limit) {
            throw new AppException(CommonError.INVALID_PAGE_REQUEST);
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
            .orElseThrow(() -> new AppException(UserError.USER_NOT_FOUND));
    }

    @Override
    public AccountResponse profileById(long id) {
        return users.findById(id)
            .map(AccountMapper::toUserResponse)
            .map(user -> AccountResponse.withBody(200, user))
            .orElseThrow(() -> new AppException(UserError.USER_NOT_FOUND));
    }

    @Override
    public AccountResponse create(CreateUserRequest request) {
        if (AppRole.fromCode(request.role()).isEmpty()) {
            throw new AppException(UserError.INVALID_ROLE);
        }
        String email = request.email();
        String phone = request.phone();
        if (email == null || email.isBlank() || request.password() == null) {
            throw new AppException(CommonError.INVALID_INPUT);
        }
        if (users.existsByEmail(email)) {
            throw new AppException(UserError.EMAIL_EXISTED);
        }
        if (phone != null && users.existsByPhone(phone)) {
            throw new AppException(UserError.PHONE_EXISTED);
        }
        try {
            var user = users.saveAndFlush(new UserEntity(email, phone, request.username(),
                PasswordHashing.encode(request.password()), request.role(), request.status(), request.age(),
                request.gender()));
            return AccountResponse.withBody(200,
                new CreatedUserResponse(user.getId(), user.getEmail(), user.getPhone(), user.getUsername(), user.getRole(), user.getStatus(),
                    user.getAge(), user.getGender()));
        } catch (DataIntegrityViolationException exception) {
            throw AccountConstraint.translate(exception);
        }
    }

    @Override
    public AccountResponse update(long id, UpdateUserRequest request) {
        if (AppRole.fromCode(request.role()).isEmpty()) {
            throw new AppException(UserError.INVALID_ROLE);
        }
        String email = request.email();
        if (email == null || email.isBlank()) {
            throw new AppException(CommonError.INVALID_INPUT);
        }
        if (users.existsByEmailAndIdNot(email, id)) {
            throw new AppException(UserError.EMAIL_EXISTED);
        }
        String password = request.password();
        String hash = password == null || password.isEmpty() ? null : PasswordHashing.encode(password);
        try {
            int updated = users.replace(id, request.username(), email, hash, request.role(), request.phone(),
                request.status(), request.imageQr(), request.age(), request.gender());
            if (updated == 0) {
                throw new AppException(UserError.USER_NOT_FOUND);
            }
            return AccountResponse.text(200, "Update success");
        } catch (DataIntegrityViolationException exception) {
            throw AccountConstraint.translate(exception);
        }
    }

    @Override
    public AccountResponse updateProfile(long id, ProfileUpdateRequest request, AccountPrincipal actor) {
        if ((request.status() != null || request.role() != null) && !actor.isAdmin()) {
            throw new AppException(CommonError.FORBIDDEN);
        }
        if (request.role() != null && AppRole.fromCode(request.role()).isEmpty()) {
            throw new AppException(UserError.INVALID_ROLE);
        }
        if (!request.hasChanges()) {
            throw new AppException(CommonError.INVALID_INPUT);
        }
        try {
            int updated = users.changeProfile(id, request.username(), request.email(), request.phone(),
                request.status(), request.imageQr(), request.image(), request.role(), request.hasAge(), request.age(),
                request.gender());
            if (updated == 0) {
                throw new AppException(UserError.USER_NOT_FOUND);
            }
            return AccountResponse.text(200, "Profile updated successfully");
        } catch (DataIntegrityViolationException exception) {
            throw AccountConstraint.translate(exception);
        }
    }

    @Override
    public AccountResponse changePassword(long id, ChangePasswordRequest request) {
        var found = users.findById(id);
        if (found.isEmpty()) {
            throw new AppException(UserError.USER_NOT_FOUND);
        }
        String currentHash = found.get().getPassword();
        if (request.currentPassword() == null || !PasswordHashing.matches(request.currentPassword(), currentHash)) {
            throw new AppException(UserError.INCORRECT_OLD_PASSWORD);
        }
        if (request.newPassword() == null) {
            throw new AppException(CommonError.INVALID_INPUT);
        }
        int changed = users.changePassword(id, currentHash, PasswordHashing.encode(request.newPassword()));
        if (changed == 0) {
            throw new AppException(UserError.INCORRECT_OLD_PASSWORD);
        }
        return AccountResponse.text(200, "Password changed successfully");
    }

    @Override
    public AccountResponse delete(long id) {
        if (users.deleteUser(id) == 0) {
            throw new AppException(UserError.USER_NOT_FOUND);
        }
        return AccountResponse.text(200, "Delete success");
    }

    private static AccountDataResponse<List<UserResponse>> views(List<UserEntity> entities) {
        return new AccountDataResponse<>(entities.stream().map(AccountMapper::toUserResponse).toList());
    }
}
