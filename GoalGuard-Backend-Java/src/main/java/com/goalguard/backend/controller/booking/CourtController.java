package com.goalguard.backend.controller.booking;

import com.goalguard.backend.base.response.BaseResponse;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.auth.LegacyToken;
import com.goalguard.backend.dto.request.booking.CreateCourtRequest;
import com.goalguard.backend.dto.request.booking.UpdateCourtApprovalRequest;
import com.goalguard.backend.dto.request.booking.UpdateCourtRequest;
import com.goalguard.backend.service.booking.CourtService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public class CourtController {
    private final CourtService service;

    @GetMapping({ApiRoutes.COURT_ALL, ApiRoutes.COURT_ALL_WITH_SLASH})
    ResponseEntity<BaseResponse<Object>> all() {
        return BaseResponse.httpSuccess(service.all());
    }

    @GetMapping(ApiRoutes.COURT_FIND)
    ResponseEntity<BaseResponse<Object>> find(@PathVariable("id") String id) {
        return BaseResponse.httpSuccess(service.find(id));
    }

    @GetMapping(ApiRoutes.COURT_SEARCH)
    ResponseEntity<BaseResponse<Object>> search(@RequestParam(name = "keyword", required = false) String keyword) {
        return BaseResponse.httpSuccess(service.search(keyword));
    }

    @GetMapping(ApiRoutes.COURT_BY_USER)
    ResponseEntity<BaseResponse<Object>> byUser(@PathVariable("id") String id) {
        return BaseResponse.httpSuccess(service.byUser(id));
    }

    @GetMapping(ApiRoutes.COURT_BY_AREA)
    ResponseEntity<BaseResponse<Object>> byArea(@PathVariable("id") String id) {
        return BaseResponse.httpSuccess(service.byArea(id));
    }

    @PostMapping(ApiRoutes.COURT_ADD)
    ResponseEntity<BaseResponse<Object>> add(@Valid @RequestBody CreateCourtRequest body) {
        return BaseResponse.httpSuccess(service.add(body));
    }

    @PutMapping(ApiRoutes.COURT_UPDATE)
    ResponseEntity<BaseResponse<Object>> update(@PathVariable("id") String id, @Valid @RequestBody UpdateCourtRequest body) {
        return BaseResponse.httpSuccess(service.update(id, body));
    }

    @PutMapping(ApiRoutes.COURT_APPROVAL)
    ResponseEntity<BaseResponse<Object>> approval(@PathVariable("id") String id, @Valid @RequestBody UpdateCourtApprovalRequest body) {
        return BaseResponse.httpSuccess(service.approval(id, body));
    }

    @DeleteMapping(ApiRoutes.COURT_DELETE)
    ResponseEntity<BaseResponse<Object>> delete(@PathVariable("id") int id,
                                  @RequestParam(required = false) Integer confirmedBookingCount,
                                  @RequestParam(required = false) Integer confirmedPaidCount,
                                  @RequestAttribute(LegacyToken.ATTRIBUTE) LegacyToken.Claims claims) {
        return BaseResponse.httpSuccess(service.delete(id, claims.userId(), confirmedBookingCount, confirmedPaidCount));
    }
}
