package com.goalguard.backend.controller.booking;

import com.goalguard.backend.dto.request.CreateRequest;
import com.goalguard.backend.dto.request.booking.ReviewRequest;
import com.goalguard.backend.service.booking.ReviewService;
import jakarta.validation.Valid;
import jakarta.validation.groups.Default;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {
    private final ReviewService service;

    ReviewController(ReviewService service) {
        this.service = service;
    }

    @GetMapping({"", "/"})
    ResponseEntity<Object> all() {
        return service.all();
    }

    @GetMapping("/{id}")
    ResponseEntity<Object> byCourt(@PathVariable("id") String id) {
        return service.byCourt(id);
    }

    @PostMapping({"", "/"})
    ResponseEntity<Object> add(@Validated({Default.class, CreateRequest.class}) @RequestBody ReviewRequest body) {
        return service.add(body);
    }

    @PutMapping("/{id}")
    ResponseEntity<Object> update(@PathVariable("id") String id, @Valid @RequestBody ReviewRequest body) {
        return service.update(id, body);
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Object> delete(@PathVariable("id") String id) {
        return service.delete(id);
    }

    @PostMapping("/delete-user-review/{id}")
    ResponseEntity<Object> deleteByCustomer(@PathVariable("id") String id, @Valid @RequestBody ReviewRequest body) {
        return service.deleteByCustomer(id, body);
    }
}
