package com.goalguard.backend.service.booking;

import com.goalguard.backend.dto.request.booking.CreateReviewRequest;
import com.goalguard.backend.dto.request.booking.DeleteCustomerReviewRequest;
import com.goalguard.backend.dto.request.booking.UpdateReviewRequest;
import org.springframework.http.ResponseEntity;

public interface ReviewService {
    ResponseEntity<Object> all();

    ResponseEntity<Object> byCourt(String id);

    ResponseEntity<Object> add(CreateReviewRequest body);

    ResponseEntity<Object> update(String id, UpdateReviewRequest body);

    ResponseEntity<Object> delete(String id);

    ResponseEntity<Object> deleteByCustomer(String id, DeleteCustomerReviewRequest body);
}
