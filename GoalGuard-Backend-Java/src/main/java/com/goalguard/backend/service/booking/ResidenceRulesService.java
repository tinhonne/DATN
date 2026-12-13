package com.goalguard.backend.service.booking;

import org.springframework.http.ResponseEntity;
import com.goalguard.backend.dto.request.booking.ResidenceRuleRequest;

public interface ResidenceRulesService {
    ResponseEntity<Object> all();

    ResponseEntity<Object> search(String query);

    ResponseEntity<Object> find(String id);

    ResponseEntity<Object> add(ResidenceRuleRequest body);

    ResponseEntity<Object> update(String id, ResidenceRuleRequest body);

    ResponseEntity<Object> delete(String id);
}
