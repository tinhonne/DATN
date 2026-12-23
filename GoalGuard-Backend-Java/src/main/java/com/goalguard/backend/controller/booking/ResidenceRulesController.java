package com.goalguard.backend.controller.booking;

import com.goalguard.backend.base.response.BaseResponse;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.dto.request.booking.CreateResidenceRuleRequest;
import com.goalguard.backend.dto.request.booking.UpdateResidenceRuleRequest;
import com.goalguard.backend.service.booking.ResidenceRulesService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public class ResidenceRulesController {
    private final ResidenceRulesService service;

    @GetMapping({ApiRoutes.RESIDENCE_RULES_ALL, ApiRoutes.RESIDENCE_RULES_ALL_WITH_SLASH})
    ResponseEntity<BaseResponse<Object>> all() {
        return BaseResponse.httpSuccess(service.all());
    }

    @GetMapping(ApiRoutes.RESIDENCE_RULES_SEARCH)
    ResponseEntity<BaseResponse<Object>> search(@RequestParam(name = "query", required = false) String query) {
        return BaseResponse.httpSuccess(service.search(query));
    }

    @GetMapping(ApiRoutes.RESIDENCE_RULES_FIND)
    ResponseEntity<BaseResponse<Object>> find(@PathVariable("ruleId") String id) {
        return BaseResponse.httpSuccess(service.find(id));
    }

    @PostMapping({ApiRoutes.RESIDENCE_RULES_ADD, ApiRoutes.RESIDENCE_RULES_ADD_WITH_SLASH})
    ResponseEntity<BaseResponse<Object>> add(@Valid @RequestBody CreateResidenceRuleRequest body) {
        return BaseResponse.httpSuccess(service.add(body));
    }

    @PutMapping(ApiRoutes.RESIDENCE_RULES_UPDATE)
    ResponseEntity<BaseResponse<Object>> update(@PathVariable("ruleId") String id, @Valid @RequestBody UpdateResidenceRuleRequest body) {
        return BaseResponse.httpSuccess(service.update(id, body));
    }

    @DeleteMapping(ApiRoutes.RESIDENCE_RULES_DELETE)
    ResponseEntity<BaseResponse<Object>> delete(@PathVariable("ruleId") String id) {
        return BaseResponse.httpSuccess(service.delete(id));
    }
}
