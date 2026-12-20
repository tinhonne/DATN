package com.goalguard.backend.service.impl.auth;

import com.goalguard.backend.auth.AccountPrincipal;
import com.goalguard.backend.dto.request.auth.CreateEmployeeRequest;
import com.goalguard.backend.dto.request.auth.UpdateEmployeeRequest;
import com.goalguard.backend.dto.response.auth.AccountDataResponse;
import com.goalguard.backend.dto.response.auth.AccountResponse;
import com.goalguard.backend.dto.response.auth.EmployeeResponse;
import com.goalguard.backend.entity.auth.EmployeeEntity;
import com.goalguard.backend.repository.auth.EmployeeRepository;
import com.goalguard.backend.service.auth.EmployeeService;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
class EmployeeServiceImpl implements EmployeeService {
    private final EmployeeRepository employees;

    EmployeeServiceImpl(EmployeeRepository employees) {
        this.employees = employees;
    }

    @Override
    public AccountResponse add(CreateEmployeeRequest request, AccountPrincipal actor) {
        if (!actor.isAdmin() && (request.userId() == null || request.userId() != actor.userId())) {
            return AccountResponse.message(403, "Forbidden");
        }
        try {
            employees.saveAndFlush(new EmployeeEntity(request.username(), request.email(),
                PasswordReset.PASSWORDS.encode(request.password()), request.role(), request.status(),
                request.employeeCode(), request.userId()));
            return AccountResponse.message(201, "Employee added successfully");
        } catch (DataIntegrityViolationException exception) {
            return duplicateEmailOrRethrow(exception);
        }
    }

    @Override
    public AccountResponse update(long id, UpdateEmployeeRequest request) {
        try {
            int updated = employees.replace(id, request.username(), request.email(), request.role(),
                request.status(), request.employeeCode());
            return updated == 0 ? notFound() : AccountResponse.message(200, "Employee updated successfully");
        } catch (DataIntegrityViolationException exception) {
            return duplicateEmailOrRethrow(exception);
        }
    }

    @Override
    public AccountResponse delete(long id) {
        return employees.deleteEmployee(id) == 0 ? notFound() : AccountResponse.message(200, "Employee deleted successfully");
    }

    @Override
    public AccountDataResponse<List<EmployeeResponse>> all() {
        return views(employees.findAll());
    }

    @Override
    public AccountResponse byId(long id) {
        return employees.findById(id).map(AccountMapper::toEmployeeResponse)
            .map(view -> AccountResponse.withBody(200, new AccountDataResponse<>(view)))
            .orElseGet(EmployeeServiceImpl::notFound);
    }

    @Override
    public AccountDataResponse<List<EmployeeResponse>> byUser(long userId) {
        return views(employees.findByUserId(userId));
    }

    private static AccountDataResponse<List<EmployeeResponse>> views(List<EmployeeEntity> entities) {
        return new AccountDataResponse<>(entities.stream().map(AccountMapper::toEmployeeResponse).toList());
    }

    private static AccountResponse notFound() {
        return AccountResponse.message(404, "Employee not found");
    }

    private static AccountResponse duplicateEmailOrRethrow(DataIntegrityViolationException exception) {
        if (AccountConstraint.isDuplicateKey(exception)) {
            return AccountResponse.message(400, "Email already exists");
        }
        throw exception;
    }
}
