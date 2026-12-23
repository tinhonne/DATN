package com.goalguard.backend.entity.booking;

import com.goalguard.backend.base.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "bookings")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BookingEntity extends BaseEntity<Integer> {
    @Column(name = "user_id")
    private Integer userId;

    @Column(name = "court_id")
    private Integer courtId;

    @Column(name = "booking_date")
    private LocalDate bookingDate;

    @Column(name = "start_time")
    private LocalTime startTime;

    @Column(name = "end_time")
    private LocalTime endTime;

    @Column(name = "payment_method")
    private String paymentMethod;

    @Column(name = "total_amount")
    private BigDecimal totalAmount;

    @Column(name = "status", insertable = false, updatable = false)
    private String status;

    public BookingEntity(Integer userId, Integer courtId, LocalDate bookingDate, LocalTime startTime,
        LocalTime endTime, String paymentMethod, BigDecimal totalAmount) {
        this.userId = userId;
        this.courtId = courtId;
        this.bookingDate = bookingDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.paymentMethod = paymentMethod;
        this.totalAmount = totalAmount;
    }
}
