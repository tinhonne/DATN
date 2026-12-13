package com.goalguard.backend.auth;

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

import static com.goalguard.backend.auth.AccountDtos.*;

@RestController
@RequestMapping("/api/employee")
class EmployeeController {
    private final EmployeeService service;

    EmployeeController(EmployeeService service) {
        this.service = service;
    }

    @PostMapping("/addEmployee")
    ResponseEntity<?> add(@RequestBody EmployeeWrite request) {
        return service.add(request).toHttp();
    }

    @PutMapping("/updateEmployee/{id}")
    ResponseEntity<?> update(@PathVariable long id, @RequestBody EmployeeWrite request) {
        return service.update(id, request).toHttp();
    }

    @DeleteMapping("/deleteEmployee/{id}")
    ResponseEntity<?> delete(@PathVariable long id) {
        return service.delete(id).toHttp();
    }

    @GetMapping("/getAllEmployees")
    Data<List<EmployeeView>> all() {
        return service.all();
    }

    @GetMapping("/getEmployeeById/{id}")
    ResponseEntity<?> byId(@PathVariable long id) {
        return service.byId(id).toHttp();
    }

    @GetMapping("/getEmployeeByUserId/{userId}")
    Data<List<EmployeeView>> byUser(@PathVariable long userId) {
        return service.byUser(userId);
    }
}
