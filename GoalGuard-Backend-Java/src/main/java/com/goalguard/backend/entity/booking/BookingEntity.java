package com.goalguard.backend.entity.booking;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "bookings")
public class BookingEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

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

    protected BookingEntity() {
    }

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

    public Integer id() {
        return id;
    }
}
