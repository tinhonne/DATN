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
import com.goalguard.backend.dto.request.auth.CreateEmployeeRequest;
import com.goalguard.backend.dto.request.auth.UpdateEmployeeRequest;
import com.goalguard.backend.dto.response.auth.AccountDataResponse;
import com.goalguard.backend.dto.response.auth.AccountResponse;
import com.goalguard.backend.dto.response.auth.EmployeeResponse;
import com.goalguard.backend.entity.auth.EmployeeEntity;
import com.goalguard.backend.repository.auth.EmployeeRepository;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
class EmployeeServiceImpl implements EmployeeService {
    private final EmployeeRepository employees;

    @Override
    public AccountResponse add(CreateEmployeeRequest request, AccountPrincipal actor) {
        if (!actor.isAdmin() && (request.userId() == null || request.userId() != actor.userId())) {
            throw new AppException(CommonError.FORBIDDEN);
        }
        try {
            employees.saveAndFlush(new EmployeeEntity(request.username(), request.email(),
                PasswordHashing.encode(request.password()), request.role(), request.status(),
                request.employeeCode(), request.userId()));
            return AccountResponse.message(201, "Employee added successfully");
        } catch (DataIntegrityViolationException exception) {
            throw AccountConstraint.translate(exception);
        }
    }

    @Override
    public AccountResponse update(long id, UpdateEmployeeRequest request) {
        try {
            int updated = employees.replace(id, request.username(), request.email(), request.role(),
                request.status(), request.employeeCode());
            if (updated == 0) {
                throw new AppException(UserError.EMPLOYEE_NOT_FOUND);
            }
            return AccountResponse.message(200, "Employee updated successfully");
        } catch (DataIntegrityViolationException exception) {
            throw AccountConstraint.translate(exception);
        }
    }

    @Override
    public AccountResponse delete(long id) {
        if (employees.deleteEmployee(id) == 0) {
            throw new AppException(UserError.EMPLOYEE_NOT_FOUND);
        }
        return AccountResponse.message(200, "Employee deleted successfully");
    }

    @Override
    public AccountDataResponse<List<EmployeeResponse>> all() {
        return views(employees.findAll());
    }

    @Override
    public AccountResponse byId(long id) {
        return employees.findById(id).map(AccountMapper::toEmployeeResponse)
            .map(view -> AccountResponse.withBody(200, new AccountDataResponse<>(view)))
            .orElseThrow(() -> new AppException(UserError.EMPLOYEE_NOT_FOUND));
    }

    @Override
    public AccountDataResponse<List<EmployeeResponse>> byUser(long userId) {
        return views(employees.findByUserId(userId));
    }

    private static AccountDataResponse<List<EmployeeResponse>> views(List<EmployeeEntity> entities) {
        return new AccountDataResponse<>(entities.stream().map(AccountMapper::toEmployeeResponse).toList());
    }
}
