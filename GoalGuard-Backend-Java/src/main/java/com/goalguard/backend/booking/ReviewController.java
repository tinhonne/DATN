package com.goalguard.backend.booking;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static com.goalguard.backend.booking.BookingDtos.*;

@RestController
@RequestMapping("/api/reviews")
class ReviewController {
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
    ResponseEntity<Object> add(@RequestBody ReviewRequest body) {
        return service.add(body);
    }

    @PutMapping("/{id}")
    ResponseEntity<Object> update(@PathVariable("id") String id, @RequestBody ReviewRequest body) {
        return service.update(id, body);
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Object> delete(@PathVariable("id") String id) {
        return service.delete(id);
    }

    @PostMapping("/delete-user-review/{id}")
    ResponseEntity<Object> deleteByCustomer(@PathVariable("id") String id, @RequestBody ReviewRequest body) {
        return service.deleteByCustomer(id, body);
    }
}
