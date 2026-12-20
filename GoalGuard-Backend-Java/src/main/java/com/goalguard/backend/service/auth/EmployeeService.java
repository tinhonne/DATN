package com.goalguard.backend.service.auth;

import com.goalguard.backend.auth.AccountPrincipal;
import com.goalguard.backend.dto.request.auth.CreateEmployeeRequest;
import com.goalguard.backend.dto.request.auth.UpdateEmployeeRequest;
import com.goalguard.backend.dto.response.auth.AccountDataResponse;
import com.goalguard.backend.dto.response.auth.AccountResponse;
import com.goalguard.backend.dto.response.auth.EmployeeResponse;
import java.util.List;

public interface EmployeeService {
    AccountResponse add(CreateEmployeeRequest request, AccountPrincipal actor);

    AccountResponse update(long id, UpdateEmployeeRequest request);

    AccountResponse delete(long id);

    AccountDataResponse<List<EmployeeResponse>> all();

    AccountResponse byId(long id);

    AccountDataResponse<List<EmployeeResponse>> byUser(long userId);
}
