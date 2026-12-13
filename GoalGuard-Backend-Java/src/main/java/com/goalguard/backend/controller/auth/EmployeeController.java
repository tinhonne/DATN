package com.goalguard.backend.controller.auth;

import com.goalguard.backend.service.auth.EmployeeService;
import com.goalguard.backend.dto.request.auth.EmployeeWriteRequest;
import com.goalguard.backend.dto.response.auth.AccountDataResponse;
import com.goalguard.backend.dto.response.auth.EmployeeResponse;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/employee")
public class EmployeeController {
    private final EmployeeService service;

    EmployeeController(EmployeeService service) {
        this.service = service;
    }

    @PostMapping("/addEmployee")
    ResponseEntity<?> add(@RequestBody EmployeeWriteRequest request) {
        return AccountHttpResponse.toHttp(service.add(request));
    }

    @PutMapping("/updateEmployee/{id}")
    ResponseEntity<?> update(@PathVariable long id, @RequestBody EmployeeWriteRequest request) {
        return AccountHttpResponse.toHttp(service.update(id, request));
    }

    @DeleteMapping("/deleteEmployee/{id}")
    ResponseEntity<?> delete(@PathVariable long id) {
        return AccountHttpResponse.toHttp(service.delete(id));
    }

    @GetMapping("/getAllEmployees")
    AccountDataResponse<List<EmployeeResponse>> all() {
        return service.all();
    }

    @GetMapping("/getEmployeeById/{id}")
    ResponseEntity<?> byId(@PathVariable long id) {
        return AccountHttpResponse.toHttp(service.byId(id));
    }

    @GetMapping("/getEmployeeByUserId/{userId}")
    AccountDataResponse<List<EmployeeResponse>> byUser(@PathVariable long userId) {
        return service.byUser(userId);
    }
}
