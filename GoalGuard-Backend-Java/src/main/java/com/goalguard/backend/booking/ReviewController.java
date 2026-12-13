package com.goalguard.backend.booking;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static com.goalguard.backend.booking.BookingJdbc.*;

@RestController
@RequestMapping("/api/reviews")
class ReviewController {
    private final BookingJdbc db;

    ReviewController(BookingJdbc db) {
        this.db = db;
    }

    @GetMapping({"", "/"})
    ResponseEntity<Object> all() {
        return run("Failed to fetch reviews", () -> ResponseEntity.ok(db.rows("""
            SELECT r.id_reviews, r.rating, r.review_text, r.id_customer, r.id_courts,
                   r.created_at, u.username AS user_name
            FROM reviews r LEFT JOIN users u ON r.id_customer = u.id
            ORDER BY r.id_reviews DESC
            """)));
    }

    @GetMapping("/{id}")
    ResponseEntity<Object> byCourt(@PathVariable("id") String id) {
        return run("Error fetching reviews", () -> {
            List<Map<String, Object>> reviews = db.rows("""
                SELECT r.*, u.username AS user_name, u.image AS user_avatar
                FROM reviews r LEFT JOIN users u ON r.id_customer = u.id
                WHERE r.id_courts = ?
                ORDER BY r.created_at DESC
                """, id);
            return reviews.isEmpty() ? message(404, "Court not found") : ResponseEntity.ok(reviews);
        });
    }

    @PostMapping({"", "/"})
    ResponseEntity<Object> add(@RequestBody Map<String, Object> body) {
        Object rating = body.get("rating");
        Object customer = body.get("id_customer");
        Object court = body.get("id_courts");
        if (!hasValue(rating) || !hasValue(customer) || !hasValue(court)) {
            return message(400, "Missing required fields");
        }

        return run("Error adding review", () -> {
            Number id = db.insert("""
                INSERT INTO reviews (rating, review_text, id_customer, id_courts) VALUES (?, ?, ?, ?)
                """, rating, body.get("review_text"), customer, court);
            return ResponseEntity.ok(Map.of("message", "Review added successfully", "id_reviews", id));
        });
    }

    @PutMapping("/{id}")
    ResponseEntity<Object> update(@PathVariable("id") String id, @RequestBody Map<String, Object> body) {
        final String error = "Lỗi khi cập nhật";
        if (!body.containsKey("rating") || !body.containsKey("review_text") || !body.containsKey("id_customer")) {
            return message(500, error);
        }
        return run(error, () -> {
            int updated = db.update("""
                UPDATE reviews SET rating = ?, review_text = ?
                WHERE id_reviews = ? AND id_customer = ?
                """, body.get("rating"), body.get("review_text"), id, body.get("id_customer"));
            return updated == 0
                ? message(403, "Bạn không có quyền sửa đánh giá này hoặc đánh giá không tồn tại")
                : message(200, "Cập nhật thành công");
        });
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Object> delete(@PathVariable("id") String id) {
        return run("Failed to delete review", () -> {
            int deleted = db.update("DELETE FROM reviews WHERE id_reviews = ?", id);
            return deleted == 0 ? message(404, "Review not found") : message(200, "Review deleted successfully");
        });
    }

    @PostMapping("/delete-user-review/{id}")
    ResponseEntity<Object> deleteByCustomer(@PathVariable("id") String id, @RequestBody Map<String, Object> body) {
        final String error = "Lỗi khi xóa";
        if (!body.containsKey("id_customer")) {
            return message(500, error);
        }
        return run(error, () -> {
            int deleted = db.update("DELETE FROM reviews WHERE id_reviews = ? AND id_customer = ?",
                id, body.get("id_customer"));
            return deleted == 0 ? message(403, "Bạn không có quyền xóa đánh giá này")
                : message(200, "Xóa thành công");
        });
    }
}
