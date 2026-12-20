package com.goalguard.backend.controller.booking;

import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.auth.LegacyToken;
import com.goalguard.backend.dto.request.booking.CreateBookingRequest;
import com.goalguard.backend.dto.request.booking.UpdateBookingStatusRequest;
import com.goalguard.backend.dto.response.booking.CourtCancellationNotice;
import com.goalguard.backend.service.booking.BookingService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class BookingController {
    private final BookingService service;

    @GetMapping(ApiRoutes.BOOKING_COURT_CANCELLATIONS)
    List<CourtCancellationNotice> courtCancellations(@RequestAttribute(LegacyToken.ATTRIBUTE) LegacyToken.Claims claims) {
        return service.courtCancellations(claims.userId());
    }

    BookingController(BookingService service) {
        this.service = service;
    }

    @PostMapping(ApiRoutes.BOOKING_BOOK)
    ResponseEntity<Object> book(@Valid @RequestBody CreateBookingRequest body) {
        return service.book(body);
    }

    @GetMapping(ApiRoutes.BOOKING_REPORT)
    ResponseEntity<Object> report(@RequestParam(name = "start_date", required = false) String start,
                                  @RequestParam(name = "end_date", required = false) String end,
                                  @RequestParam(name = "user_id", required = false) String ownerId) {
        return service.report(start, end, ownerId);
    }

    @GetMapping(ApiRoutes.BOOKING_HISTORY)
    ResponseEntity<Object> history(@PathVariable("user_id") String userId) {
        return service.history(userId);
    }

    @GetMapping(ApiRoutes.BOOKING_BY_COURT)
    ResponseEntity<Object> byCourt(@PathVariable("court_id") String courtId) {
        return service.byCourt(courtId);
    }

    @PutMapping(ApiRoutes.BOOKING_UPDATE_STATUS)
    ResponseEntity<Object> updateStatus(@PathVariable("id") String id, @Valid @RequestBody UpdateBookingStatusRequest body) {
        return service.updateStatus(id, body);
    }

    @GetMapping(ApiRoutes.BOOKING_BY_USER)
    ResponseEntity<Object> byUser(@PathVariable("user_id") String userId) {
        return service.byUser(userId);
    }

    @GetMapping(ApiRoutes.BOOKING_BY_COURT_OWNER)
    ResponseEntity<Object> byCourtOwner(@PathVariable("user_id") String userId) {
        return service.byCourtOwner(userId);
    }

    @GetMapping(ApiRoutes.BOOKING_BY_ID)
    ResponseEntity<Object> byId(@PathVariable("id") String id) {
        return service.byId(id);
    }
}
