package com.goalguard.backend.auth;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.goalguard.backend.auth.AccountDtos.*;

@Service
class EmployeeService {
    private final EmployeeRepository employees;

    EmployeeService(EmployeeRepository employees) {
        this.employees = employees;
    }

    AccountResponse add(EmployeeWrite request) {
        if (request.password() == null) {
            return AccountResponse.message(400, "Password is required");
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

    AccountResponse update(long id, EmployeeWrite request) {
        try {
            int updated = employees.replace(id, request.username(), request.email(), request.role(),
                request.status(), request.employeeCode());
            return updated == 0 ? notFound() : AccountResponse.message(200, "Employee updated successfully");
        } catch (DataIntegrityViolationException exception) {
            return duplicateEmailOrRethrow(exception);
        }
    }

    AccountResponse delete(long id) {
        return employees.deleteEmployee(id) == 0 ? notFound() : AccountResponse.message(200, "Employee deleted successfully");
    }

    Data<List<EmployeeView>> all() {
        return views(employees.findAll());
    }

    AccountResponse byId(long id) {
        return employees.findById(id).map(EmployeeView::from)
            .map(view -> AccountResponse.withBody(200, new Data<>(view)))
            .orElseGet(EmployeeService::notFound);
    }

    Data<List<EmployeeView>> byUser(long userId) {
        return views(employees.findByUserId(userId));
    }

    private static Data<List<EmployeeView>> views(List<EmployeeEntity> entities) {
        return new Data<>(entities.stream().map(EmployeeView::from).toList());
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
