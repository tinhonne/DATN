package com.goalguard.backend.booking;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static com.goalguard.backend.booking.BookingDtos.*;

@RestController
@RequestMapping("/api/courts")
class CourtController {
    private final CourtService service;

    CourtController(CourtService service) {
        this.service = service;
    }

    @GetMapping({"", "/"})
    ResponseEntity<Object> all() {
        return service.all();
    }

    @GetMapping("/{id}")
    ResponseEntity<Object> find(@PathVariable("id") String id) {
        return service.find(id);
    }

    @GetMapping("/search")
    ResponseEntity<Object> search(@RequestParam(name = "keyword", required = false) String keyword) {
        return service.search(keyword);
    }

    @GetMapping("/user/{id}")
    ResponseEntity<Object> byUser(@PathVariable("id") String id) {
        return service.byUser(id);
    }

    @GetMapping("/area/{id}")
    ResponseEntity<Object> byArea(@PathVariable("id") String id) {
        return service.byArea(id);
    }

    @PostMapping("/add")
    ResponseEntity<Object> add(@RequestBody CourtRequest body) {
        return service.add(body);
    }

    @PutMapping("/update/{id}")
    ResponseEntity<Object> update(@PathVariable("id") String id, @RequestBody CourtRequest body) {
        return service.update(id, body);
    }

    @PutMapping("/{id}/update-approval-status")
    ResponseEntity<Object> approval(@PathVariable("id") String id, @RequestBody CourtRequest body) {
        return service.approval(id, body);
    }

    @DeleteMapping("/delete/{id}")
    ResponseEntity<Object> delete(@PathVariable("id") String id) {
        return service.delete(id);
    }
}
