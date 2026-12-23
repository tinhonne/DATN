package com.goalguard.backend.service.booking;

import com.goalguard.backend.exception.AppException;
import com.goalguard.backend.exception.error.CommonError;
import com.goalguard.backend.exception.error.BookingError;
import com.goalguard.backend.dto.request.booking.CreateReviewRequest;
import com.goalguard.backend.dto.request.booking.DeleteCustomerReviewRequest;
import com.goalguard.backend.dto.request.booking.UpdateReviewRequest;
import com.goalguard.backend.dto.response.booking.ReviewCreated;
import com.goalguard.backend.repository.booking.BookingEntityRepository;
import com.goalguard.backend.repository.booking.BookingRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.goalguard.backend.util.booking.BookingResponses.*;

@Service
public class ReviewServiceImpl implements ReviewService {
    private final com.goalguard.backend.service.content.NotificationService notices;
    private final BookingRepository db;
    private final BookingEntityRepository entities;

    ReviewServiceImpl(BookingRepository db, BookingEntityRepository entities, com.goalguard.backend.service.content.NotificationService notices) {
        this.notices = notices;
        this.db = db;
        this.entities = entities;
    }

    @Override
    public ResponseEntity<Object> all() {
        return ResponseEntity.ok(db.reviews());
    }

    @Override
    public ResponseEntity<Object> byCourt(String id) {
        if (!db.courtExists(id)) {
            throw new AppException(BookingError.COURT_NOT_FOUND);
        }
        return ResponseEntity.ok(db.reviewsByCourt(id));
    }

    @Override
    @Transactional
    public ResponseEntity<Object> add(CreateReviewRequest body) {
        int id = entities.createReview(body.rating(), body.reviewText(), body.customerId(), body.courtId());
        notices.reviewCreated(id);
        return ResponseEntity.ok(new ReviewCreated("Review added successfully", id));
    }

    @Override
    public ResponseEntity<Object> update(String id, UpdateReviewRequest body) {
        int updated = db.updateReview(id, body.rating(), body.reviewText(), body.customerId());
        if (updated == 0) {
            throw new AppException(CommonError.FORBIDDEN);
        }
        return message(200, "Cập nhật thành công");
    }

    @Override
    public ResponseEntity<Object> delete(String id) {
        int deleted = db.deleteReview(id);
        if (deleted == 0) {
            throw new AppException(BookingError.REVIEW_NOT_FOUND);
        }
        return message(200, "Review deleted successfully");
    }

    @Override
    public ResponseEntity<Object> deleteByCustomer(String id, DeleteCustomerReviewRequest body) {
        int deleted = db.deleteCustomerReview(id, body.customerId());
        if (deleted == 0) {
            throw new AppException(CommonError.FORBIDDEN);
        }
        return message(200, "Xóa thành công");
    }
}
