package com.goalguard.backend.service.auth;

import com.goalguard.backend.dto.request.auth.EmployeeWriteRequest;
import com.goalguard.backend.dto.response.auth.AccountDataResponse;
import com.goalguard.backend.dto.response.auth.EmployeeResponse;
import com.goalguard.backend.dto.response.auth.AccountResponse;
import java.util.List;

public interface EmployeeService {
    AccountResponse add(EmployeeWriteRequest request);

    AccountResponse update(long id, EmployeeWriteRequest request);

    AccountResponse delete(long id);

    AccountDataResponse<List<EmployeeResponse>> all();

    AccountResponse byId(long id);

    AccountDataResponse<List<EmployeeResponse>> byUser(long userId);
}
