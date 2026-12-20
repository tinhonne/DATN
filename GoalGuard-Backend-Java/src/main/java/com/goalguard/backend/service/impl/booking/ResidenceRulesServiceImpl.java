package com.goalguard.backend.service.impl.booking;

import com.goalguard.backend.exception.AppException;
import com.goalguard.backend.exception.error.CommonError;
import com.goalguard.backend.dto.request.booking.CreateResidenceRuleRequest;
import com.goalguard.backend.dto.request.booking.UpdateResidenceRuleRequest;
import com.goalguard.backend.dto.response.booking.RuleResult;
import com.goalguard.backend.repository.booking.BookingEntityRepository;
import com.goalguard.backend.repository.booking.BookingRepository;
import com.goalguard.backend.service.booking.ResidenceRulesService;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import static com.goalguard.backend.service.impl.booking.BookingResponses.*;

@Service
public class ResidenceRulesServiceImpl implements ResidenceRulesService {
    private final BookingRepository db;
    private final BookingEntityRepository entities;

    ResidenceRulesServiceImpl(BookingRepository db, BookingEntityRepository entities) {
        this.db = db;
        this.entities = entities;
    }

    @Override
    public ResponseEntity<Object> all() {
        return ResponseEntity.ok(db.residenceRules());
    }

    @Override
    public ResponseEntity<Object> search(String query) {
        String search = "%" + (query == null ? "undefined" : query) + "%";
        return ResponseEntity.ok(db.searchResidenceRules(search));
    }

    @Override
    public ResponseEntity<Object> find(String id) {
        List<Map<String, Object>> rows = db.residenceRuleById(id);
        if (rows.isEmpty()) {
            throw new AppException(CommonError.RESOURCE_NOT_FOUND);
        }
        return ResponseEntity.ok(rows.get(0));
    }

    @Override
    public ResponseEntity<Object> add(CreateResidenceRuleRequest body) {
        entities.createResidenceRule(body.title(), body.content());
        return result(201, "Residence rule added successfully", true);
    }

    @Override
    public ResponseEntity<Object> update(String id, UpdateResidenceRuleRequest body) {
        db.updateResidenceRule(id, body.title(), body.content());
        return result(200, "Residence rule updated successfully", true);
    }

    @Override
    public ResponseEntity<Object> delete(String id) {
        db.deleteResidenceRule(id);
        return result(200, "Residence rule deleted successfully", true);
    }

    private static ResponseEntity<Object> result(int statusCode, String text, boolean success) {
        return ResponseEntity.status(statusCode).body(new RuleResult(text, success));
    }
}
