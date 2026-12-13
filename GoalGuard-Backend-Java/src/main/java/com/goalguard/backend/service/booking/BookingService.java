package com.goalguard.backend.service.booking;

import org.springframework.http.ResponseEntity;
import com.goalguard.backend.dto.request.booking.BookingRequest;
import com.goalguard.backend.dto.request.booking.BookingStatusRequest;

public interface BookingService {
    ResponseEntity<Object> book(BookingRequest body);

    ResponseEntity<Object> report(String start, String end, String ownerId);

    ResponseEntity<Object> history(String userId);

    ResponseEntity<Object> byCourt(String courtId);

    ResponseEntity<Object> updateStatus(String id, BookingStatusRequest body);

    ResponseEntity<Object> byUser(String userId);

    ResponseEntity<Object> byCourtOwner(String userId);

    ResponseEntity<Object> byId(String id);
}
