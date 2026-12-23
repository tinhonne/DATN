package com.goalguard.backend.entity.booking;

import com.goalguard.backend.base.entity.BaseEntity;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "reviews")
@AttributeOverride(name = "id", column = @Column(name = "id_reviews"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReviewEntity extends BaseEntity<Integer> {
    @Column(name = "rating")
    private Integer rating;

    @Column(name = "review_text")
    private String reviewText;

    @Column(name = "id_customer")
    private Integer customerId;

    @Column(name = "id_courts")
    private Integer courtId;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    public ReviewEntity(Integer rating, String reviewText, Integer customerId, Integer courtId) {
        this.rating = rating;
        this.reviewText = reviewText;
        this.customerId = customerId;
        this.courtId = courtId;
    }
}
