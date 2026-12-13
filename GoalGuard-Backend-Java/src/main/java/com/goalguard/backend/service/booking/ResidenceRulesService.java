package com.goalguard.backend.service.booking;

import com.goalguard.backend.dto.request.booking.CreateResidenceRuleRequest;
import com.goalguard.backend.dto.request.booking.UpdateResidenceRuleRequest;
import org.springframework.http.ResponseEntity;

public interface ResidenceRulesService {
    ResponseEntity<Object> all();

    ResponseEntity<Object> search(String query);

    ResponseEntity<Object> find(String id);

    ResponseEntity<Object> add(CreateResidenceRuleRequest body);

    ResponseEntity<Object> update(String id, UpdateResidenceRuleRequest body);

    ResponseEntity<Object> delete(String id);
}
