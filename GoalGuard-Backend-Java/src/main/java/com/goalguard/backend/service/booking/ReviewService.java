package com.goalguard.backend.service.booking;

import org.springframework.http.ResponseEntity;
import com.goalguard.backend.dto.request.booking.ReviewRequest;

public interface ReviewService {
    ResponseEntity<Object> all();

    ResponseEntity<Object> byCourt(String id);

    ResponseEntity<Object> add(ReviewRequest body);

    ResponseEntity<Object> update(String id, ReviewRequest body);

    ResponseEntity<Object> delete(String id);

    ResponseEntity<Object> deleteByCustomer(String id, ReviewRequest body);
}
