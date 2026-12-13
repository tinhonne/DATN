package com.goalguard.backend.booking;

import java.sql.SQLException;
import java.util.Map;

import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static com.goalguard.backend.booking.BookingJdbc.*;

@RestController
@RequestMapping("/api/courts")
class CourtController {
    private static final String SELECT_COURTS = """
        SELECT c.*, f.type AS field_type, a.name AS area, u.username AS user_name,
               r.avg_rating, COALESCE(r.review_count, 0) AS review_count,
               COALESCE(b.booking_count, 0) AS booking_count
        FROM courts c
        LEFT JOIN field_types f ON c.id_field_types = f.id
        LEFT JOIN areas a ON c.id_areas = a.id
        LEFT JOIN users u ON c.id_users = u.id
        LEFT JOIN (
            SELECT id_courts, ROUND(AVG(rating), 1) AS avg_rating, COUNT(*) AS review_count
            FROM reviews GROUP BY id_courts
        ) r ON c.id = r.id_courts
        LEFT JOIN (
            SELECT court_id, COUNT(*) AS booking_count FROM bookings GROUP BY court_id
        ) b ON c.id = b.court_id
        """;
    private static final String DUPLICATE_NAME = "Tên sân đã tồn tại";
    private static final String[] EDITABLE_FIELDS = {
        "name", "id_areas", "id_field_types", "id_users", "approval_status", "status", "price", "image", "description"
    };
    private final BookingJdbc db;

    CourtController(BookingJdbc db) {
        this.db = db;
    }

    @GetMapping({"", "/"})
    ResponseEntity<Object> all() {
        return run("Error getting courts", () -> ResponseEntity.ok(db.rows(SELECT_COURTS)));
    }

    @GetMapping("/{id}")
    ResponseEntity<Object> find(@PathVariable("id") String id) {
        return run("Error getting court",
            () -> first(db.rows(SELECT_COURTS + " WHERE c.id = ?", id), "Court not found"));
    }

    @GetMapping("/search")
    ResponseEntity<Object> search(@RequestParam(name = "keyword", required = false) String keyword) {
        String search = keyword == null ? "undefined" : keyword;
        return run("Error searching courts",
            () -> ResponseEntity.ok(db.rows("SELECT * FROM courts WHERE name LIKE ?", "%" + search + "%")));
    }

    @GetMapping("/user/{id}")
    ResponseEntity<Object> byUser(@PathVariable("id") String id) {
        return run("Error getting courts by user id",
            () -> ResponseEntity.ok(db.rows(SELECT_COURTS + " WHERE c.id_users = ?", id)));
    }

    @GetMapping("/area/{id}")
    ResponseEntity<Object> byArea(@PathVariable("id") String id) {
        return run("Error getting courts by area id",
            () -> ResponseEntity.ok(db.rows(SELECT_COURTS + " WHERE c.id_areas = ?", id)));
    }

    @PostMapping("/add")
    ResponseEntity<Object> add(@RequestBody Map<String, Object> body) {
        return run("Error adding court", () -> {
            Object name = body.get("name");
            if (db.nameExists("courts", "name", name, null)) {
                return message(200, DUPLICATE_NAME);
            }
            Number id = db.insert("""
                INSERT INTO courts (name, id_areas, id_field_types, id_users, status, price, image, description)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, name, body.get("id_areas"), body.get("id_field_types"), body.get("id_users"),
                body.get("status"), body.get("price"), body.get("image"), body.get("description"));
            return ResponseEntity.ok(echo(id, fields(body, "name", "id_areas", "id_field_types",
                "id_users", "status", "price", "image", "description")));
        });
    }

    @PutMapping("/update/{id}")
    ResponseEntity<Object> update(@PathVariable("id") String id, @RequestBody Map<String, Object> body) {
        Map<String, Object> changes = fields(body, EDITABLE_FIELDS);
        if (changes.isEmpty()) {
            return message(500, "Error updating court");
        }
        return run("Error updating court", () -> {
            if (changes.containsKey("name") && db.nameExists("courts", "name", changes.get("name"), id)) {
                return message(200, DUPLICATE_NAME);
            }
            db.updateColumns("courts", id, changes);
            return ResponseEntity.ok(echo(id, changes));
        });
    }

    @PutMapping("/{id}/update-approval-status")
    ResponseEntity<Object> approval(@PathVariable("id") String id, @RequestBody Map<String, Object> body) {
        String error = "Error updating approval status of court";
        if (!body.containsKey("approval_status")) {
            return message(500, error);
        }
        return run(error, () -> {
            db.update("UPDATE courts SET approval_status = ? WHERE id = ?", body.get("approval_status"), id);
            return ResponseEntity.ok(echo(id, fields(body, "approval_status")));
        });
    }

    @DeleteMapping("/delete/{id}")
    ResponseEntity<Object> delete(@PathVariable("id") String id) {
        return run("Error deleting court", () -> {
            try {
                db.update("DELETE FROM courts WHERE id = ?", id);
                return message(200, "Court deleted successfully");
            } catch (DataAccessException failure) {
                if (failure.getMostSpecificCause() instanceof SQLException sql && sql.getErrorCode() == 1451) {
                    return message(200, "Không thể xóa sân này vì đã có đặt sân liên kết đến nó.");
                }
                throw failure;
            }
        });
    }
}
