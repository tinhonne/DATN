package com.goalguard.backend.service.booking;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import com.goalguard.backend.service.content.NotificationService;
import com.goalguard.backend.exception.AppException;
import com.goalguard.backend.exception.error.CommonError;
import com.goalguard.backend.exception.error.BookingError;
import com.goalguard.backend.dto.request.booking.CreateCourtRequest;
import com.goalguard.backend.dto.request.booking.UpdateCourtApprovalRequest;
import com.goalguard.backend.dto.request.booking.UpdateCourtRequest;
import com.goalguard.backend.dto.response.booking.CourtDeletionResponse;
import com.goalguard.backend.repository.booking.BookingEntityRepository;
import com.goalguard.backend.repository.booking.BookingRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.goalguard.backend.util.booking.BookingResponses.*;

@Service
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public class CourtServiceImpl implements CourtService {
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private final NotificationService notices;
    private final BookingRepository db;
    private final BookingEntityRepository entities;

    @Override
    public ResponseEntity<Object> all() {
        return ResponseEntity.ok(db.courts());
    }

    @Override
    public ResponseEntity<Object> find(String id) {
        return first(db.courtById(id), BookingError.COURT_NOT_FOUND);
    }

    @Override
    public ResponseEntity<Object> search(String keyword) {
        String search = keyword == null ? "undefined" : keyword;
        return ResponseEntity.ok(db.searchCourts("%" + search + "%"));
    }

    @Override
    public ResponseEntity<Object> byUser(String id) {
        return ResponseEntity.ok(db.courtsByUser(id));
    }

    @Override
    public ResponseEntity<Object> byArea(String id) {
        return ResponseEntity.ok(db.courtsByArea(id));
    }

    @Override
    @Transactional
    public ResponseEntity<Object> add(CreateCourtRequest body) {
        String name = body.name();
        if (db.courtNameExists(name, null)) {
            throw new AppException(BookingError.COURT_EXISTED);
        }
        int id = entities.createCourt(name, body.areaId(), body.fieldTypeId(), body.userId(),
            body.status(), body.price(), body.image(), body.description());
        notices.court(id, "created");
        return ResponseEntity.ok(echo(id, fields("name", name, "id_areas", body.areaId(), "id_field_types", body.fieldTypeId(),
            "id_users", body.userId(), "status", body.status(), "price", body.price(),
            "image", body.image(), "description", body.description())));
    }

    @Override
    @Transactional
    public ResponseEntity<Object> update(String id, UpdateCourtRequest body) {
        Map<String, Object> changes = fields("name", body.name(), "id_areas", body.areaId(),
            "id_field_types", body.fieldTypeId(), "approval_status", body.approvalStatus());
        putIfSupplied(changes, "id_users", body.hasUserId(), body.userId());
        putIfSupplied(changes, "status", body.hasStatus(), body.status());
        putIfSupplied(changes, "price", body.hasPrice(), body.price());
        putIfSupplied(changes, "image", body.hasImage(), body.image());
        putIfSupplied(changes, "description", body.hasDescription(), body.description());
        if (changes.isEmpty()) {
            throw new AppException(CommonError.INVALID_INPUT);
        }
        if (changes.containsKey("name") && db.courtNameExists(changes.get("name"), id)) {
            throw new AppException(BookingError.COURT_EXISTED);
        }
        if (body.approvalStatus() != null) notices.court(Long.parseLong(id), body.approvalStatus());
        if ("inactive".equals(body.status())) notices.courtSuspended(Long.parseLong(id));
        db.updateCourt(id, changes);
        return ResponseEntity.ok(echo(id, changes));
    }

    @Override
    @Transactional
    public ResponseEntity<Object> approval(String id, UpdateCourtApprovalRequest body) {
        notices.court(Long.parseLong(id), body.approvalStatus());
        db.updateCourtApproval(id, body.approvalStatus());
        return ResponseEntity.ok(echo(id, Map.of("approval_status", body.approvalStatus())));
    }

    @Override
    @Transactional
    public ResponseEntity<Object> delete(int id, long operatorId, Integer confirmedBookingCount, Integer confirmedPaidCount) {
        if (!db.isAdministrator(operatorId)) {
            throw new AppException(CommonError.FORBIDDEN);
        }
        if (!db.lockActiveCourt(id)) {
            throw new AppException(BookingError.COURT_NOT_FOUND);
        }

        LocalDateTime now = LocalDateTime.now(VIETNAM);
        List<String> upcoming = db.lockUpcomingBookingStatuses(id, now);
        int count = upcoming.size();
        int paidCount = (int) upcoming.stream().filter("final"::equalsIgnoreCase).count();
        if (count > 0 && (!Integer.valueOf(count).equals(confirmedBookingCount)
            || !Integer.valueOf(paidCount).equals(confirmedPaidCount))) {
            throw new AppException(BookingError.COURT_HAS_BOOKINGS,
                Map.of("upcomingBookings", count, "paidBookings", paidCount));
        }

        if (count > 0) {
            db.cancelUpcomingBookings(id, now);
            notices.cancelled(id);
        }
        db.softDeleteCourt(id, now);
        return ResponseEntity.ok(new CourtDeletionResponse("Xóa sân thành công", count, paidCount));
    }
}
