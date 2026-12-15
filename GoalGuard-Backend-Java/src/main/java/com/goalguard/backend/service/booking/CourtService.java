package com.goalguard.backend.service.booking;

import com.goalguard.backend.dto.request.booking.CreateCourtRequest;
import com.goalguard.backend.dto.request.booking.UpdateCourtApprovalRequest;
import com.goalguard.backend.dto.request.booking.UpdateCourtRequest;
import org.springframework.http.ResponseEntity;

public interface CourtService {
    ResponseEntity<Object> all();

    ResponseEntity<Object> find(String id);

    ResponseEntity<Object> search(String keyword);

    ResponseEntity<Object> byUser(String id);

    ResponseEntity<Object> byArea(String id);

    ResponseEntity<Object> add(CreateCourtRequest body);

    ResponseEntity<Object> update(String id, UpdateCourtRequest body);

    ResponseEntity<Object> approval(String id, UpdateCourtApprovalRequest body);

    ResponseEntity<Object> delete(int id, long operatorId, Integer confirmedBookingCount, Integer confirmedPaidCount);
}
