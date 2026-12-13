package com.goalguard.backend.service.impl.booking;

import com.goalguard.backend.dto.request.booking.CreateCourtRequest;
import com.goalguard.backend.dto.request.booking.UpdateCourtApprovalRequest;
import com.goalguard.backend.dto.request.booking.UpdateCourtRequest;
import com.goalguard.backend.repository.booking.BookingEntityRepository;
import com.goalguard.backend.repository.booking.BookingRepository;
import com.goalguard.backend.service.booking.CourtService;
import java.sql.SQLException;
import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import static com.goalguard.backend.service.impl.booking.BookingResponses.*;

@Service
public class CourtServiceImpl implements CourtService {
    private static final String DUPLICATE_NAME = "Tên sân đã tồn tại";
    private final BookingRepository db;
    private final BookingEntityRepository entities;

    CourtServiceImpl(BookingRepository db, BookingEntityRepository entities) {
        this.db = db;
        this.entities = entities;
    }

    @Override
    public ResponseEntity<Object> all() {
        return run("Error getting courts", () -> ResponseEntity.ok(db.courts()));
    }

    @Override
    public ResponseEntity<Object> find(String id) {
        return run("Error getting court",
            () -> first(db.courtById(id), "Court not found"));
    }

    @Override
    public ResponseEntity<Object> search(String keyword) {
        String search = keyword == null ? "undefined" : keyword;
        return run("Error searching courts",
            () -> ResponseEntity.ok(db.searchCourts("%" + search + "%")));
    }

    @Override
    public ResponseEntity<Object> byUser(String id) {
        return run("Error getting courts by user id",
            () -> ResponseEntity.ok(db.courtsByUser(id)));
    }

    @Override
    public ResponseEntity<Object> byArea(String id) {
        return run("Error getting courts by area id",
            () -> ResponseEntity.ok(db.courtsByArea(id)));
    }

    @Override
    public ResponseEntity<Object> add(CreateCourtRequest body) {
        return run("Error adding court", () -> {
            String name = body.name();
            if (db.courtNameExists(name, null)) {
                return message(200, DUPLICATE_NAME);
            }
            int id = entities.createCourt(name, body.areaId(), body.fieldTypeId(), body.userId(),
                body.status(), body.price(), body.image(), body.description());
            return ResponseEntity.ok(echo(id, fields("name", name, "id_areas", body.areaId(), "id_field_types", body.fieldTypeId(),
                "id_users", body.userId(), "status", body.status(), "price", body.price(),
                "image", body.image(), "description", body.description())));
        });
    }

    @Override
    public ResponseEntity<Object> update(String id, UpdateCourtRequest body) {
        Map<String, Object> changes = fields("name", body.name(), "id_areas", body.areaId(),
            "id_field_types", body.fieldTypeId(), "approval_status", body.approvalStatus());
        putIfSupplied(changes, "id_users", body.hasUserId(), body.userId());
        putIfSupplied(changes, "status", body.hasStatus(), body.status());
        putIfSupplied(changes, "price", body.hasPrice(), body.price());
        putIfSupplied(changes, "image", body.hasImage(), body.image());
        putIfSupplied(changes, "description", body.hasDescription(), body.description());
        if (changes.isEmpty()) {
            return message(400, "Không có thông tin sân để cập nhật");
        }
        return run("Error updating court", () -> {
            if (changes.containsKey("name") && db.courtNameExists(changes.get("name"), id)) {
                return message(200, DUPLICATE_NAME);
            }
            db.updateCourt(id, changes);
            return ResponseEntity.ok(echo(id, changes));
        });
    }

    @Override
    public ResponseEntity<Object> approval(String id, UpdateCourtApprovalRequest body) {
        String error = "Error updating approval status of court";
        return run(error, () -> {
            db.updateCourtApproval(id, body.approvalStatus());
            return ResponseEntity.ok(echo(id, Map.of("approval_status", body.approvalStatus())));
        });
    }

    @Override
    public ResponseEntity<Object> delete(String id) {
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
