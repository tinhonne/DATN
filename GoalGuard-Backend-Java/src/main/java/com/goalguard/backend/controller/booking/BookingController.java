package com.goalguard.backend.controller.booking;

import com.goalguard.backend.base.response.BaseResponse;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.auth.LegacyToken;
import com.goalguard.backend.auth.AccountPrincipal;
import com.goalguard.backend.dto.request.booking.CreateBookingRequest;
import com.goalguard.backend.dto.request.booking.UpdateBookingStatusRequest;
import com.goalguard.backend.dto.response.booking.CourtCancellationNotice;
import com.goalguard.backend.service.booking.BookingService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public class BookingController {
    private final BookingService service;

    @GetMapping(ApiRoutes.BOOKING_COURT_CANCELLATIONS)
    BaseResponse<List<CourtCancellationNotice>> courtCancellations(@RequestAttribute(LegacyToken.ATTRIBUTE) LegacyToken.Claims claims) {
        return BaseResponse.success(service.courtCancellations(claims.userId()));
    }

    @PostMapping(ApiRoutes.BOOKING_BOOK)
    ResponseEntity<BaseResponse<Object>> book(@Valid @RequestBody CreateBookingRequest body) {
        return BaseResponse.httpSuccess(service.book(body));
    }

    @GetMapping(ApiRoutes.BOOKING_REPORT)
    ResponseEntity<BaseResponse<Object>> report(@RequestParam(name = "start_date", required = false) String start,
                                  @RequestParam(name = "end_date", required = false) String end,
                                  @RequestParam(name = "user_id", required = false) String ownerId) {
        return BaseResponse.httpSuccess(service.report(start, end, ownerId));
    }

    @GetMapping(ApiRoutes.BOOKING_HISTORY)
    ResponseEntity<BaseResponse<Object>> history(@PathVariable("user_id") String userId) {
        return BaseResponse.httpSuccess(service.history(userId));
    }

    @GetMapping(ApiRoutes.BOOKING_BY_COURT)
    ResponseEntity<BaseResponse<Object>> byCourt(@PathVariable("court_id") String courtId) {
        return BaseResponse.httpSuccess(service.byCourt(courtId));
    }

    @PutMapping(ApiRoutes.BOOKING_UPDATE_STATUS)
    ResponseEntity<BaseResponse<Object>> updateStatus(@PathVariable("id") String id, @Valid @RequestBody UpdateBookingStatusRequest body,
                                        @RequestAttribute(AccountPrincipal.ATTRIBUTE) AccountPrincipal actor) {
        return BaseResponse.httpSuccess(service.updateStatus(id, body, actor));
    }

    @GetMapping(ApiRoutes.BOOKING_BY_USER)
    ResponseEntity<BaseResponse<Object>> byUser(@PathVariable("user_id") String userId) {
        return BaseResponse.httpSuccess(service.byUser(userId));
    }

    @GetMapping(ApiRoutes.BOOKING_BY_COURT_OWNER)
    ResponseEntity<BaseResponse<Object>> byCourtOwner(@PathVariable("user_id") String userId) {
        return BaseResponse.httpSuccess(service.byCourtOwner(userId));
    }

    @GetMapping(ApiRoutes.BOOKING_BY_ID)
    ResponseEntity<BaseResponse<Object>> byId(@PathVariable("id") String id) {
        return BaseResponse.httpSuccess(service.byId(id));
    }
}
