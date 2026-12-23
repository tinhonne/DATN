package com.goalguard.backend.controller.auth;

import com.goalguard.backend.base.response.BaseResponse;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import com.goalguard.backend.auth.AccountPrincipal;
import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.dto.request.auth.CreateEmployeeRequest;
import com.goalguard.backend.dto.request.auth.UpdateEmployeeRequest;
import com.goalguard.backend.dto.response.auth.AccountDataResponse;
import com.goalguard.backend.dto.response.auth.EmployeeResponse;
import com.goalguard.backend.service.auth.EmployeeService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public class EmployeeController {
    private final EmployeeService service;

    @PostMapping(ApiRoutes.EMPLOYEE_ADD)
    ResponseEntity<BaseResponse<Object>> add(@Valid @RequestBody CreateEmployeeRequest request,
                          @RequestAttribute(AccountPrincipal.ATTRIBUTE) AccountPrincipal actor) {
        return AccountHttpResponse.toHttp(service.add(request, actor));
    }

    @PutMapping(ApiRoutes.EMPLOYEE_UPDATE)
    ResponseEntity<BaseResponse<Object>> update(@PathVariable long id, @Valid @RequestBody UpdateEmployeeRequest request) {
        return AccountHttpResponse.toHttp(service.update(id, request));
    }

    @DeleteMapping(ApiRoutes.EMPLOYEE_DELETE)
    ResponseEntity<BaseResponse<Object>> delete(@PathVariable long id) {
        return AccountHttpResponse.toHttp(service.delete(id));
    }

    @GetMapping(ApiRoutes.EMPLOYEE_ALL)
    BaseResponse<AccountDataResponse<List<EmployeeResponse>>> all() {
        return BaseResponse.success(service.all());
    }

    @GetMapping(ApiRoutes.EMPLOYEE_BY_ID)
    ResponseEntity<BaseResponse<Object>> byId(@PathVariable long id) {
        return AccountHttpResponse.toHttp(service.byId(id));
    }

    @GetMapping(ApiRoutes.EMPLOYEE_BY_USER)
    BaseResponse<AccountDataResponse<List<EmployeeResponse>>> byUser(@PathVariable long userId) {
        return BaseResponse.success(service.byUser(userId));
    }
}
