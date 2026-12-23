package com.goalguard.backend.service.booking;

import com.goalguard.backend.dto.request.booking.CreateBookingRequest;
import com.goalguard.backend.auth.AccountPrincipal;
import com.goalguard.backend.dto.request.booking.UpdateBookingStatusRequest;
import com.goalguard.backend.dto.response.booking.CourtCancellationNotice;
import java.util.List;
import org.springframework.http.ResponseEntity;

public interface BookingService {
    List<CourtCancellationNotice> courtCancellations(long userId);

    ResponseEntity<Object> book(CreateBookingRequest body);

    ResponseEntity<Object> report(String start, String end, String ownerId);

    ResponseEntity<Object> history(String userId);

    ResponseEntity<Object> byCourt(String courtId);

    ResponseEntity<Object> updateStatus(String id, UpdateBookingStatusRequest body, AccountPrincipal actor);

    ResponseEntity<Object> byUser(String userId);

    ResponseEntity<Object> byCourtOwner(String userId);

    ResponseEntity<Object> byId(String id);
}
