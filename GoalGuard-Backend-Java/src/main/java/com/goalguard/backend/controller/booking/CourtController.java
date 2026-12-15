package com.goalguard.backend.controller.booking;

import com.goalguard.backend.auth.LegacyToken;
import com.goalguard.backend.dto.request.booking.CreateCourtRequest;
import com.goalguard.backend.dto.request.booking.UpdateCourtApprovalRequest;
import com.goalguard.backend.dto.request.booking.UpdateCourtRequest;
import com.goalguard.backend.service.booking.CourtService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/courts")
public class CourtController {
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
    ResponseEntity<Object> add(@Valid @RequestBody CreateCourtRequest body) {
        return service.add(body);
    }

    @PutMapping("/update/{id}")
    ResponseEntity<Object> update(@PathVariable("id") String id, @Valid @RequestBody UpdateCourtRequest body) {
        return service.update(id, body);
    }

    @PutMapping("/{id}/update-approval-status")
    ResponseEntity<Object> approval(@PathVariable("id") String id, @Valid @RequestBody UpdateCourtApprovalRequest body) {
        return service.approval(id, body);
    }

    @DeleteMapping("/delete/{id}")
    ResponseEntity<Object> delete(@PathVariable("id") int id,
                                  @RequestParam(required = false) Integer confirmedBookingCount,
                                  @RequestParam(required = false) Integer confirmedPaidCount,
                                  @RequestAttribute(LegacyToken.ATTRIBUTE) LegacyToken.Claims claims) {
        return service.delete(id, claims.userId(), confirmedBookingCount, confirmedPaidCount);
    }
}
