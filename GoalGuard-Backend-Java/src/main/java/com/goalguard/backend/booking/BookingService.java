package com.goalguard.backend.booking;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import org.springframework.dao.DataRetrievalFailureException;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.goalguard.backend.booking.BookingJdbc.*;

@Service
class BookingService {
    private static final LocalTime PEAK_START = LocalTime.of(16, 0);
    private static final BigDecimal PEAK_MULTIPLIER = new BigDecimal("1.25");
    private static final BigDecimal MINUTES_PER_HOUR = BigDecimal.valueOf(60);
    private final BookingJdbc db;

    BookingService(BookingJdbc db) {
        this.db = db;
    }

    @Transactional
    public ResponseEntity<Object> book(Map<String, Object> body, LocalDate date, LocalTime start, LocalTime end) {
        Object courtId = body.get("court_id");

        // Lock the court before checking its schedule, including dates with no bookings yet.
        List<Map<String, Object>> courts = db.rows("SELECT price FROM courts WHERE id = ? FOR UPDATE", courtId);
        if (courts.isEmpty() || courts.get(0).get("price") == null) {
            throw new DataRetrievalFailureException("Court price unavailable");
        }

        List<Map<String, Object>> conflicts = db.rows("""
            SELECT id FROM bookings
            WHERE court_id = ? AND booking_date = ?
              AND start_time < ? AND end_time > ?
            LIMIT 1
            FOR UPDATE
            """, courtId, date, end, start);
        if (!conflicts.isEmpty()) {
            return message(200, "Booking time conflicts with existing booking");
        }

        BigDecimal rate = new BigDecimal(courts.get(0).get("price").toString());
        BigDecimal total = price(rate, start, end);
        Number id = db.insert("""
            INSERT INTO bookings
                (user_id, court_id, booking_date, start_time, end_time, payment_method, total_amount)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """, body.get("user_id"), courtId, date, start, end, body.get("payment_method"), total);

        Map<String, Object> result = echo(id,
            fields(body, "user_id", "court_id", "booking_date", "start_time", "end_time", "payment_method"));
        result.put("total_amount", total);
        return ResponseEntity.ok(result);
    }

    static BigDecimal price(BigDecimal rate, LocalTime start, LocalTime end) {
        long minutes = ChronoUnit.MINUTES.between(start, end);
        LocalTime startOfPeak = start.isBefore(PEAK_START) ? PEAK_START : start;
        long peakMinutes = end.isAfter(startOfPeak) ? ChronoUnit.MINUTES.between(startOfPeak, end) : 0;
        long standardMinutes = minutes - peakMinutes;
        BigDecimal weightedMinutes = BigDecimal.valueOf(standardMinutes)
            .add(BigDecimal.valueOf(peakMinutes).multiply(PEAK_MULTIPLIER));
        return rate.multiply(weightedMinutes).divide(MINUTES_PER_HOUR, 2, RoundingMode.HALF_UP);
    }
}
