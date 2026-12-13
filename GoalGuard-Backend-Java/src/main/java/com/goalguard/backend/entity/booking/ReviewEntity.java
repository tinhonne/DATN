package com.goalguard.backend.entity.booking;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "reviews")
public class ReviewEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reviews")
    private Integer id;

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

    protected ReviewEntity() {
    }

    public ReviewEntity(Integer rating, String reviewText, Integer customerId, Integer courtId) {
        this.rating = rating;
        this.reviewText = reviewText;
        this.customerId = customerId;
        this.courtId = courtId;
    }

    public Integer id() {
        return id;
    }
}
