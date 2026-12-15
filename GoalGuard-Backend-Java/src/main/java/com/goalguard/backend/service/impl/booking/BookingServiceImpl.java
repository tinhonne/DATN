package com.goalguard.backend.service.impl.booking;

import com.goalguard.backend.dto.request.booking.CreateBookingRequest;
import com.goalguard.backend.dto.request.booking.UpdateBookingStatusRequest;
import com.goalguard.backend.dto.response.booking.CourtCancellationNotice;
import com.goalguard.backend.repository.booking.BookingEntityRepository;
import com.goalguard.backend.repository.booking.BookingRepository;
import com.goalguard.backend.service.booking.BookingService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static com.goalguard.backend.service.impl.booking.BookingResponses.*;

@Service
public class BookingServiceImpl implements BookingService {
    private static final LocalTime PEAK_START = LocalTime.of(16, 0);
    private static final BigDecimal PEAK_MULTIPLIER = new BigDecimal("1.25");
    private static final BigDecimal MINUTES_PER_HOUR = BigDecimal.valueOf(60);
    private final BookingRepository db;
    private final BookingEntityRepository entities;
    private final TransactionTemplate transaction;

    BookingServiceImpl(BookingRepository db, BookingEntityRepository entities, PlatformTransactionManager transactions) {
        this.db = db;
        this.entities = entities;
        this.transaction = new TransactionTemplate(transactions);
    }

    @Override
    public List<CourtCancellationNotice> courtCancellations(long userId) {
        return db.courtCancellations(userId);
    }

    @Override
    public ResponseEntity<Object> book(CreateBookingRequest body) {
        LocalDate date;
        LocalTime start;
        LocalTime end;
        try {
            date = LocalDate.parse(body.bookingDate());
            start = LocalTime.parse(body.startTime());
            end = LocalTime.parse(body.endTime());
        } catch (DateTimeParseException exception) {
            return message(400, "Ngày hoặc giờ đặt sân không đúng định dạng");
        }
        if (!end.isAfter(start)) {
            return message(400, "Giờ kết thúc phải sau giờ bắt đầu");
        }
        return run("Error booking court", () -> transaction.execute(status -> reserve(body, date, start, end)));
    }

    private ResponseEntity<Object> reserve(CreateBookingRequest body, LocalDate date, LocalTime start, LocalTime end) {
        Integer courtId = body.courtId();
        // Lock the court before checking its schedule, even when the date has no bookings.
        BigDecimal rate = entities.lockCourtPrice(courtId);
        if (rate == null) {
            return message(409, "Sân hiện không thể đặt lịch");
        }
        if (db.bookingOverlaps(courtId, date, start, end)) {
            return message(200, "Booking time conflicts with existing booking");
        }
        BigDecimal total = price(rate, start, end);
        int id = entities.createBooking(body.userId(), courtId, date, start, end, body.paymentMethod(), total);

        Map<String, Object> result = Map.of("user_id", body.userId(), "court_id", courtId,
            "booking_date", body.bookingDate(), "start_time", body.startTime(), "end_time", body.endTime(),
            "payment_method", body.paymentMethod(), "total_amount", total);
        return ResponseEntity.ok(echo(id, result));
    }

    @Override
    public ResponseEntity<Object> report(String start, String end, String ownerId) {
        if (!isDate(start) || !isDate(end)) {
            return message(400, "Invalid date format. Please use YYYY-MM-DD.");
        }
        return run("Error generating detailed revenue report",
            () -> ResponseEntity.ok(db.bookingRevenue(start, end, ownerId)));
    }

    @Override
    public ResponseEntity<Object> history(String userId) {
        return run("Error getting booking history", () -> ResponseEntity.ok(db.bookingHistory(userId)));
    }

    @Override
    public ResponseEntity<Object> byCourt(String courtId) {
        return run("Error getting booking by court id",
            () -> ResponseEntity.ok(db.bookingsByCourt(courtId)));
    }

    @Override
    public ResponseEntity<Object> updateStatus(String id, UpdateBookingStatusRequest body) {
        String error = "Error updating booking status";
        return run(error, () -> {
            String status = body.status();
            if ("rejected".equals(status)) {
                return db.deleteBooking(id) == 0
                    ? message(409, "Lịch đã bị hủy do sân ngừng hoạt động hoặc không còn tồn tại")
                    : message(200, "Booking rejected and deleted successfully");
            }
            return db.updateBookingStatus(id, status) == 0
                ? message(409, "Lịch đã bị hủy do sân ngừng hoạt động hoặc không còn tồn tại")
                : message(200, "Booking status updated successfully");
        });
    }

    @Override
    public ResponseEntity<Object> byUser(String userId) {
        return run("Error getting booking by user id",
            () -> ResponseEntity.ok(db.bookingsByUser(userId)));
    }

    @Override
    public ResponseEntity<Object> byCourtOwner(String userId) {
        return run("Error getting booking by user id",
            () -> ResponseEntity.ok(db.bookingsByCourtOwner(userId)));
    }

    @Override
    public ResponseEntity<Object> byId(String id) {
        return run("Error getting booking by ID", () -> {
            List<Map<String, Object>> rows = db.bookingById(id);
            return rows.isEmpty() ? ResponseEntity.ok().build() : ResponseEntity.ok(rows.get(0));
        });
    }

    private static boolean isDate(String date) {
        if (date == null || !date.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
            return false;
        }
        try {
            LocalDate.parse(date);
            return true;
        } catch (DateTimeParseException invalidDate) {
            return false;
        }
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
