package com.goalguard.backend.service.booking;

import org.springframework.http.ResponseEntity;
import com.goalguard.backend.dto.request.booking.CourtRequest;

public interface CourtService {
    ResponseEntity<Object> all();

    ResponseEntity<Object> find(String id);

    ResponseEntity<Object> search(String keyword);

    ResponseEntity<Object> byUser(String id);

    ResponseEntity<Object> byArea(String id);

    ResponseEntity<Object> add(CourtRequest body);

    ResponseEntity<Object> update(String id, CourtRequest body);

    ResponseEntity<Object> approval(String id, CourtRequest body);

    ResponseEntity<Object> delete(String id);
}
