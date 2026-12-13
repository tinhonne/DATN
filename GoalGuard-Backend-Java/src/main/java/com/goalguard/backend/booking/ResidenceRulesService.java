package com.goalguard.backend.booking;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import static com.goalguard.backend.booking.BookingResponses.*;
import static com.goalguard.backend.booking.BookingDtos.*;

@Service
class ResidenceRulesService {
    private final BookingRepository db;
    private final BookingEntities entities;

    ResidenceRulesService(BookingRepository db, BookingEntities entities) {
        this.db = db;
        this.entities = entities;
    }

    ResponseEntity<Object> all() {
        return run("Error getting residence rules",
            () -> ResponseEntity.ok(db.residenceRules()));
    }

    ResponseEntity<Object> search(String query) {
        String search = "%" + (query == null ? "undefined" : query) + "%";
        return run("Error searching residence rules", () -> ResponseEntity.ok(db.searchResidenceRules(search)));
    }

    ResponseEntity<Object> find(String id) {
        return run("Error getting residence rule", () -> {
            List<Map<String, Object>> rows = db.residenceRuleById(id);
            if (rows.isEmpty()) {
                return result(404, "Residence rule not found", false);
            }
            return ResponseEntity.ok(rows.get(0));
        });
    }

    ResponseEntity<Object> add(ResidenceRuleRequest body) {
        return run("Error adding residence rule", () -> {
            entities.createResidenceRule(body.get("title"), body.get("content"));
            return result(201, "Residence rule added successfully", true);
        });
    }

    ResponseEntity<Object> update(String id, ResidenceRuleRequest body) {
        return run("Error updating residence rule", () -> {
            db.updateResidenceRule(id, body.get("title"), body.get("content"));
            return result(200, "Residence rule updated successfully", true);
        });
    }

    ResponseEntity<Object> delete(String id) {
        return run("Error deleting residence rule", () -> {
            db.deleteResidenceRule(id);
            return result(200, "Residence rule deleted successfully", true);
        });
    }

    private static ResponseEntity<Object> result(int statusCode, String text, boolean success) {
        return ResponseEntity.status(statusCode).body(new RuleResult(text, success));
    }
}
