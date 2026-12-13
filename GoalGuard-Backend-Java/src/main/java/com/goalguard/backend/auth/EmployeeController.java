package com.goalguard.backend.auth;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/employee")
class EmployeeController {
    private final JdbcTemplate jdbc;
    private final AccountQueries accounts;

    EmployeeController(JdbcTemplate jdbc, AccountQueries accounts) {
        this.jdbc = jdbc;
        this.accounts = accounts;
    }

    @PostMapping("/addEmployee")
    ResponseEntity<?> add(@RequestBody Employee request) {
        if (request.password() == null) {
            return message(400, "Password is required");
        }
        try {
            jdbc.update("""
                INSERT INTO employees (username, email, password, role, status, employee_code, user_id)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, request.username(), request.email(), PasswordReset.PASSWORDS.encode(request.password()),
                request.role(), request.status(), request.employeeCode(), request.userId());
            return message(201, "Employee added successfully");
        } catch (DuplicateKeyException exception) {
            return message(400, "Email already exists");
        }
    }

    @PutMapping("/updateEmployee/{id}")
    ResponseEntity<?> update(@PathVariable long id, @RequestBody Employee request) {
        try {
            int updated = jdbc.update("""
                UPDATE employees SET username = ?, email = ?, role = ?, status = ?, employee_code = ? WHERE id = ?
                """, request.username(), request.email(), request.role(), request.status(), request.employeeCode(), id);
            return updated == 0 ? message(404, "Employee not found") : message(200, "Employee updated successfully");
        } catch (DuplicateKeyException exception) {
            return message(400, "Email already exists");
        }
    }

    @DeleteMapping("/deleteEmployee/{id}")
    ResponseEntity<?> delete(@PathVariable long id) {
        return jdbc.update("DELETE FROM employees WHERE id = ?", id) == 0
            ? message(404, "Employee not found")
            : message(200, "Employee deleted successfully");
    }

    @GetMapping("/getAllEmployees")
    Map<String, Object> all() {
        return Map.of("data", jdbc.queryForList("SELECT " + AccountQueries.EMPLOYEE_COLUMNS + " FROM employees"));
    }

    @GetMapping("/getEmployeeById/{id}")
    ResponseEntity<?> byId(@PathVariable long id) {
        var employee = accounts.first("SELECT " + AccountQueries.EMPLOYEE_COLUMNS + " FROM employees WHERE id = ?", id);
        if (employee.isEmpty()) {
            return message(404, "Employee not found");
        }
        return ResponseEntity.ok(Map.of("data", employee.get()));
    }

    @GetMapping("/getEmployeeByUserId/{userId}")
    Map<String, Object> byUser(@PathVariable long userId) {
        return Map.of("data", jdbc.queryForList(
            "SELECT " + AccountQueries.EMPLOYEE_COLUMNS + " FROM employees WHERE user_id = ?", userId));
    }

    private static ResponseEntity<?> message(int status, String text) {
        return ResponseEntity.status(status).body(Map.of("message", text));
    }

    record Employee(String username, String email, String password, String role,
                    String status, String employeeCode, Long userId) {
    }
}
