package com.goalguard.backend.controller.booking;

import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.dto.request.booking.CreateReviewRequest;
import com.goalguard.backend.dto.request.booking.DeleteCustomerReviewRequest;
import com.goalguard.backend.dto.request.booking.UpdateReviewRequest;
import com.goalguard.backend.service.booking.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class ReviewController {
    private final ReviewService service;

    ReviewController(ReviewService service) {
        this.service = service;
    }

    @GetMapping({ApiRoutes.REVIEW_ALL, ApiRoutes.REVIEW_ALL_WITH_SLASH})
    ResponseEntity<Object> all() {
        return service.all();
    }

    @GetMapping(ApiRoutes.REVIEW_BY_COURT)
    ResponseEntity<Object> byCourt(@PathVariable("id") String id) {
        return service.byCourt(id);
    }

    @PostMapping({ApiRoutes.REVIEW_ADD, ApiRoutes.REVIEW_ADD_WITH_SLASH})
    ResponseEntity<Object> add(@Valid @RequestBody CreateReviewRequest body) {
        return service.add(body);
    }

    @PutMapping(ApiRoutes.REVIEW_UPDATE)
    ResponseEntity<Object> update(@PathVariable("id") String id, @Valid @RequestBody UpdateReviewRequest body) {
        return service.update(id, body);
    }

    @DeleteMapping(ApiRoutes.REVIEW_DELETE)
    ResponseEntity<Object> delete(@PathVariable("id") String id) {
        return service.delete(id);
    }

    @PostMapping(ApiRoutes.REVIEW_DELETE_BY_CUSTOMER)
    ResponseEntity<Object> deleteByCustomer(@PathVariable("id") String id, @Valid @RequestBody DeleteCustomerReviewRequest body) {
        return service.deleteByCustomer(id, body);
    }
}
