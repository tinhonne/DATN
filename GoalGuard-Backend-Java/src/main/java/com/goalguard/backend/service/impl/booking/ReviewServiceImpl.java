package com.goalguard.backend.service.impl.booking;

import com.goalguard.backend.service.booking.ReviewService;
import com.goalguard.backend.repository.booking.BookingRepository;
import com.goalguard.backend.repository.booking.BookingEntityRepository;

import com.goalguard.backend.dto.request.booking.ReviewRequest;
import com.goalguard.backend.dto.response.booking.ReviewCreated;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import static com.goalguard.backend.service.impl.booking.BookingResponses.*;

@Service
public class ReviewServiceImpl implements ReviewService {
    private final BookingRepository db;
    private final BookingEntityRepository entities;

    ReviewServiceImpl(BookingRepository db, BookingEntityRepository entities) {
        this.db = db;
        this.entities = entities;
    }

    @Override
    public ResponseEntity<Object> all() {
        return run("Failed to fetch reviews", () -> ResponseEntity.ok(db.reviews()));
    }

    @Override
    public ResponseEntity<Object> byCourt(String id) {
        return run("Error fetching reviews", () -> {
            List<Map<String, Object>> reviews = db.reviewsByCourt(id);
            return reviews.isEmpty() ? message(404, "Court not found") : ResponseEntity.ok(reviews);
        });
    }

    @Override
    public ResponseEntity<Object> add(ReviewRequest body) {
        Object rating = body.get("rating");
        Object customer = body.get("id_customer");
        Object court = body.get("id_courts");
        if (!hasValue(rating) || !hasValue(customer) || !hasValue(court)) {
            return message(400, "Missing required fields");
        }

        return run("Error adding review", () -> {
            int id = entities.createReview(rating, body.get("review_text"), customer, court);
            return ResponseEntity.ok(new ReviewCreated("Review added successfully", id));
        });
    }

    @Override
    public ResponseEntity<Object> update(String id, ReviewRequest body) {
        final String error = "Lỗi khi cập nhật";
        if (!body.containsKey("rating") || !body.containsKey("review_text") || !body.containsKey("id_customer")) {
            return message(400, "rating, review_text và id_customer là bắt buộc");
        }
        return run(error, () -> {
            int updated = db.updateReview(id, body.get("rating"), body.get("review_text"), body.get("id_customer"));
            return updated == 0
                ? message(403, "Bạn không có quyền sửa đánh giá này hoặc đánh giá không tồn tại")
                : message(200, "Cập nhật thành công");
        });
    }

    @Override
    public ResponseEntity<Object> delete(String id) {
        return run("Failed to delete review", () -> {
            int deleted = db.deleteReview(id);
            return deleted == 0 ? message(404, "Review not found") : message(200, "Review deleted successfully");
        });
    }

    @Override
    public ResponseEntity<Object> deleteByCustomer(String id, ReviewRequest body) {
        final String error = "Lỗi khi xóa";
        if (!body.containsKey("id_customer")) {
            return message(400, "id_customer là bắt buộc");
        }
        return run(error, () -> {
            int deleted = db.deleteCustomerReview(id, body.get("id_customer"));
            return deleted == 0 ? message(403, "Bạn không có quyền xóa đánh giá này")
                : message(200, "Xóa thành công");
        });
    }
}
