package com.goalguard.backend.controller.booking;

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
@RequestMapping("/api/booking")
public class BookingController {
    private final BookingService service;

    @GetMapping("/my-court-cancellations")
    List<CourtCancellationNotice> courtCancellations(@RequestAttribute(LegacyToken.ATTRIBUTE) LegacyToken.Claims claims) {
        return service.courtCancellations(claims.userId());
    }

    BookingController(BookingService service) {
        this.service = service;
    }

    @PostMapping("/book")
    ResponseEntity<Object> book(@Valid @RequestBody CreateBookingRequest body) {
        return service.book(body);
    }

    @GetMapping("/revenue-report")
    ResponseEntity<Object> report(@RequestParam(name = "start_date", required = false) String start,
                                  @RequestParam(name = "end_date", required = false) String end,
                                  @RequestParam(name = "user_id", required = false) String ownerId) {
        return service.report(start, end, ownerId);
    }

    @GetMapping("/history/{user_id}")
    ResponseEntity<Object> history(@PathVariable("user_id") String userId) {
        return service.history(userId);
    }

    @GetMapping("/court/{court_id}")
    ResponseEntity<Object> byCourt(@PathVariable("court_id") String courtId) {
        return service.byCourt(courtId);
    }

    @PutMapping("/{id}/update-status")
    ResponseEntity<Object> updateStatus(@PathVariable("id") String id, @Valid @RequestBody UpdateBookingStatusRequest body) {
        return service.updateStatus(id, body);
    }

    @GetMapping("/user/{user_id}")
    ResponseEntity<Object> byUser(@PathVariable("user_id") String userId) {
        return service.byUser(userId);
    }

    @GetMapping("/userCourts/{user_id}")
    ResponseEntity<Object> byCourtOwner(@PathVariable("user_id") String userId) {
        return service.byCourtOwner(userId);
    }

    @GetMapping("/{id}")
    ResponseEntity<Object> byId(@PathVariable("id") String id) {
        return service.byId(id);
    }
}
