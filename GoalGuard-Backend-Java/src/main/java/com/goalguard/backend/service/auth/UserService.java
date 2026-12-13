package com.goalguard.backend.service.auth;

import com.goalguard.backend.dto.request.auth.UserWriteRequest;
import com.goalguard.backend.dto.request.auth.ProfileUpdateRequest;
import com.goalguard.backend.dto.request.auth.ChangePasswordRequest;
import com.goalguard.backend.dto.response.auth.AccountDataResponse;
import com.goalguard.backend.dto.response.auth.UserResponse;
import com.goalguard.backend.dto.response.auth.AccountResponse;
import com.goalguard.backend.auth.LegacyToken;
import java.util.List;

public interface UserService {
    AccountResponse listUsers(long page, int limit);

    AccountDataResponse<List<UserResponse>> searchByEmail(String email);

    AccountResponse profile(LegacyToken.Claims claims);

    AccountResponse profileById(long id);

    AccountResponse create(UserWriteRequest request);

    AccountResponse update(long id, UserWriteRequest request);

    AccountResponse updateProfile(long id, ProfileUpdateRequest request);

    AccountResponse changePassword(long id, ChangePasswordRequest request);

    AccountResponse delete(long id);
}
