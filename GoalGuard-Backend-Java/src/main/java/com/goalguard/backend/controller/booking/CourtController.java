package com.goalguard.backend.controller.booking;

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
public class CourtController {
    private final CourtService service;

    CourtController(CourtService service) {
        this.service = service;
    }

    @GetMapping({ApiRoutes.COURT_ALL, ApiRoutes.COURT_ALL_WITH_SLASH})
    ResponseEntity<Object> all() {
        return service.all();
    }

    @GetMapping(ApiRoutes.COURT_FIND)
    ResponseEntity<Object> find(@PathVariable("id") String id) {
        return service.find(id);
    }

    @GetMapping(ApiRoutes.COURT_SEARCH)
    ResponseEntity<Object> search(@RequestParam(name = "keyword", required = false) String keyword) {
        return service.search(keyword);
    }

    @GetMapping(ApiRoutes.COURT_BY_USER)
    ResponseEntity<Object> byUser(@PathVariable("id") String id) {
        return service.byUser(id);
    }

    @GetMapping(ApiRoutes.COURT_BY_AREA)
    ResponseEntity<Object> byArea(@PathVariable("id") String id) {
        return service.byArea(id);
    }

    @PostMapping(ApiRoutes.COURT_ADD)
    ResponseEntity<Object> add(@Valid @RequestBody CreateCourtRequest body) {
        return service.add(body);
    }

    @PutMapping(ApiRoutes.COURT_UPDATE)
    ResponseEntity<Object> update(@PathVariable("id") String id, @Valid @RequestBody UpdateCourtRequest body) {
        return service.update(id, body);
    }

    @PutMapping(ApiRoutes.COURT_APPROVAL)
    ResponseEntity<Object> approval(@PathVariable("id") String id, @Valid @RequestBody UpdateCourtApprovalRequest body) {
        return service.approval(id, body);
    }

    @DeleteMapping(ApiRoutes.COURT_DELETE)
    ResponseEntity<Object> delete(@PathVariable("id") int id,
                                  @RequestParam(required = false) Integer confirmedBookingCount,
                                  @RequestParam(required = false) Integer confirmedPaidCount,
                                  @RequestAttribute(LegacyToken.ATTRIBUTE) LegacyToken.Claims claims) {
        return service.delete(id, claims.userId(), confirmedBookingCount, confirmedPaidCount);
    }
}
