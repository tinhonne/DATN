package com.goalguard.backend.booking;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static com.goalguard.backend.booking.BookingJdbc.*;

@RestController
@RequestMapping("/api/residence-rules")
class ResidenceRulesController {
    private final BookingJdbc db;

    ResidenceRulesController(BookingJdbc db) {
        this.db = db;
    }

    @GetMapping({"", "/"})
    ResponseEntity<Object> all() {
        return run("Error getting residence rules",
            () -> ResponseEntity.ok(db.rows("SELECT * FROM residence_rules")));
    }

    @GetMapping("/search")
    ResponseEntity<Object> search(@RequestParam(name = "query", required = false) String query) {
        String search = "%" + (query == null ? "undefined" : query) + "%";
        return run("Error searching residence rules", () -> ResponseEntity.ok(db.rows(
            "SELECT * FROM residence_rules WHERE title LIKE ? OR content LIKE ?", search, search)));
    }

    @GetMapping("/{ruleId}")
    ResponseEntity<Object> find(@PathVariable("ruleId") String id) {
        return run("Error getting residence rule", () -> {
            List<Map<String, Object>> rows = db.rows("SELECT * FROM residence_rules WHERE id = ?", id);
            if (rows.isEmpty()) {
                return result(404, "Residence rule not found", false);
            }
            return ResponseEntity.ok(rows.get(0));
        });
    }

    @PostMapping({"", "/"})
    ResponseEntity<Object> add(@RequestBody Map<String, Object> body) {
        return run("Error adding residence rule", () -> {
            db.update("INSERT INTO residence_rules (title, content) VALUES (?, ?)",
                body.get("title"), body.get("content"));
            return result(201, "Residence rule added successfully", true);
        });
    }

    @PutMapping("/{ruleId}")
    ResponseEntity<Object> update(@PathVariable("ruleId") String id, @RequestBody Map<String, Object> body) {
        return run("Error updating residence rule", () -> {
            db.update("UPDATE residence_rules SET title = ?, content = ? WHERE id = ?",
                body.get("title"), body.get("content"), id);
            return result(200, "Residence rule updated successfully", true);
        });
    }

    @DeleteMapping("/{ruleId}")
    ResponseEntity<Object> delete(@PathVariable("ruleId") String id) {
        return run("Error deleting residence rule", () -> {
            db.update("DELETE FROM residence_rules WHERE id = ?", id);
            return result(200, "Residence rule deleted successfully", true);
        });
    }

    private static ResponseEntity<Object> result(int statusCode, String text, boolean success) {
        return ResponseEntity.status(statusCode).body(Map.of("message", text, "status", success));
    }
}
