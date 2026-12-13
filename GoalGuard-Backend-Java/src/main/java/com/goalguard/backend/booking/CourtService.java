package com.goalguard.backend.booking;

import java.sql.SQLException;
import java.util.Map;

import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import static com.goalguard.backend.booking.BookingResponses.*;
import static com.goalguard.backend.booking.BookingDtos.*;

@Service
class CourtService {
    private static final String DUPLICATE_NAME = "Tên sân đã tồn tại";
    private static final String[] EDITABLE_FIELDS = {
        "name", "id_areas", "id_field_types", "id_users", "approval_status", "status", "price", "image", "description"
    };
    private final BookingRepository db;
    private final BookingEntities entities;

    CourtService(BookingRepository db, BookingEntities entities) {
        this.db = db;
        this.entities = entities;
    }

    ResponseEntity<Object> all() {
        return run("Error getting courts", () -> ResponseEntity.ok(db.courts()));
    }

    ResponseEntity<Object> find(String id) {
        return run("Error getting court",
            () -> first(db.courtById(id), "Court not found"));
    }

    ResponseEntity<Object> search(String keyword) {
        String search = keyword == null ? "undefined" : keyword;
        return run("Error searching courts",
            () -> ResponseEntity.ok(db.searchCourts("%" + search + "%")));
    }

    ResponseEntity<Object> byUser(String id) {
        return run("Error getting courts by user id",
            () -> ResponseEntity.ok(db.courtsByUser(id)));
    }

    ResponseEntity<Object> byArea(String id) {
        return run("Error getting courts by area id",
            () -> ResponseEntity.ok(db.courtsByArea(id)));
    }

    ResponseEntity<Object> add(CourtRequest body) {
        return run("Error adding court", () -> {
            Object name = body.get("name");
            if (db.courtNameExists(name, null)) {
                return message(200, DUPLICATE_NAME);
            }
            int id = entities.createCourt(name, body.get("id_areas"), body.get("id_field_types"), body.get("id_users"),
                body.get("status"), body.get("price"), body.get("image"), body.get("description"));
            return ResponseEntity.ok(echo(id, fields(body, "name", "id_areas", "id_field_types",
                "id_users", "status", "price", "image", "description")));
        });
    }

    ResponseEntity<Object> update(String id, CourtRequest body) {
        Map<String, Object> changes = fields(body, EDITABLE_FIELDS);
        if (changes.isEmpty()) {
            return message(500, "Error updating court");
        }
        return run("Error updating court", () -> {
            if (changes.containsKey("name") && db.courtNameExists(changes.get("name"), id)) {
                return message(200, DUPLICATE_NAME);
            }
            db.updateCourt(id, changes);
            return ResponseEntity.ok(echo(id, changes));
        });
    }

    ResponseEntity<Object> approval(String id, CourtRequest body) {
        String error = "Error updating approval status of court";
        if (!body.containsKey("approval_status")) {
            return message(500, error);
        }
        return run(error, () -> {
            db.updateCourtApproval(id, body.get("approval_status"));
            return ResponseEntity.ok(echo(id, fields(body, "approval_status")));
        });
    }

    ResponseEntity<Object> delete(String id) {
        return run("Error deleting court", () -> {
            try {
                db.deleteCourt(id);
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
