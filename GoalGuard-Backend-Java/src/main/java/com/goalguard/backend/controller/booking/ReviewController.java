package com.goalguard.backend.controller.booking;

import com.goalguard.backend.base.response.BaseResponse;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.dto.request.booking.CreateReviewRequest;
import com.goalguard.backend.dto.request.booking.DeleteCustomerReviewRequest;
import com.goalguard.backend.dto.request.booking.UpdateReviewRequest;
import com.goalguard.backend.service.booking.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public class ReviewController {
    private final ReviewService service;

    @GetMapping({ApiRoutes.REVIEW_ALL, ApiRoutes.REVIEW_ALL_WITH_SLASH})
    ResponseEntity<BaseResponse<Object>> all() {
        return BaseResponse.httpSuccess(service.all());
    }

    @GetMapping(ApiRoutes.REVIEW_BY_COURT)
    ResponseEntity<BaseResponse<Object>> byCourt(@PathVariable("id") String id) {
        return BaseResponse.httpSuccess(service.byCourt(id));
    }

    @PostMapping({ApiRoutes.REVIEW_ADD, ApiRoutes.REVIEW_ADD_WITH_SLASH})
    ResponseEntity<BaseResponse<Object>> add(@Valid @RequestBody CreateReviewRequest body) {
        return BaseResponse.httpSuccess(service.add(body));
    }

    @PutMapping(ApiRoutes.REVIEW_UPDATE)
    ResponseEntity<BaseResponse<Object>> update(@PathVariable("id") String id, @Valid @RequestBody UpdateReviewRequest body) {
        return BaseResponse.httpSuccess(service.update(id, body));
    }

    @DeleteMapping(ApiRoutes.REVIEW_DELETE)
    ResponseEntity<BaseResponse<Object>> delete(@PathVariable("id") String id) {
        return BaseResponse.httpSuccess(service.delete(id));
    }

    @PostMapping(ApiRoutes.REVIEW_DELETE_BY_CUSTOMER)
    ResponseEntity<BaseResponse<Object>> deleteByCustomer(@PathVariable("id") String id, @Valid @RequestBody DeleteCustomerReviewRequest body) {
        return BaseResponse.httpSuccess(service.deleteByCustomer(id, body));
    }
}
