package com.goalguard.backend.booking;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static com.goalguard.backend.booking.BookingJdbc.*;

@RestController
@RequestMapping("/api/booking")
class BookingController {
    private static final String SELECT_WITH_CUSTOMER_AND_OWNER = """
        SELECT b.*, c.name AS court_name, customer.username AS user_name,
               customer.phone AS phone, owner.username AS owner_name
        FROM bookings b
        INNER JOIN courts c ON b.court_id = c.id
        INNER JOIN users customer ON b.user_id = customer.id
        INNER JOIN users owner ON c.id_users = owner.id
        """;
    private final BookingJdbc db;
    private final BookingService service;

    BookingController(BookingJdbc db, BookingService service) {
        this.db = db;
        this.service = service;
    }

    @PostMapping("/book")
    ResponseEntity<Object> book(@RequestBody Map<String, Object> body) {
        LocalTime start;
        LocalTime end;
        try {
            start = LocalTime.parse(String.valueOf(body.get("start_time")), DateTimeFormatter.ISO_LOCAL_TIME);
            end = LocalTime.parse(String.valueOf(body.get("end_time")), DateTimeFormatter.ISO_LOCAL_TIME);
        } catch (DateTimeParseException invalidTime) {
            return message(500, "Error booking court");
        }
        if (!end.isAfter(start)) {
            return message(200, "booking time wrong endtime and start");
        }
        try {
            LocalDate date = LocalDate.parse(String.valueOf(body.get("booking_date")));
            return run("Error booking court", () -> service.book(body, date, start, end));
        } catch (DateTimeParseException invalidDate) {
            return message(500, "Error booking court");
        }
    }

    @GetMapping("/revenue-report")
    ResponseEntity<Object> report(@RequestParam(name = "start_date", required = false) String start,
                                  @RequestParam(name = "end_date", required = false) String end,
                                  @RequestParam(name = "user_id", required = false) String ownerId) {
        if (!isDate(start) || !isDate(end)) {
            return message(400, "Invalid date format. Please use YYYY-MM-DD.");
        }
        String sql = """
            SELECT courts.name AS court_name, COUNT(bookings.id) AS booking_count,
                   SUM(bookings.total_amount) AS total_revenue
            FROM bookings INNER JOIN courts ON bookings.court_id = courts.id
            WHERE bookings.booking_date BETWEEN ? AND ?
            """;
        return run("Error generating detailed revenue report", () -> {
            if (ownerId != null && !ownerId.isEmpty()) {
                return ResponseEntity.ok(db.rows(sql + " AND courts.id_users = ? GROUP BY courts.name",
                    start, end, ownerId));
            }
            return ResponseEntity.ok(db.rows(sql + " GROUP BY courts.name", start, end));
        });
    }

    @GetMapping("/history/{user_id}")
    ResponseEntity<Object> history(@PathVariable("user_id") String userId) {
        return run("Error getting booking history", () -> ResponseEntity.ok(db.rows("""
            SELECT bookings.*, courts.name
            FROM bookings INNER JOIN courts ON bookings.court_id = courts.id
            WHERE bookings.user_id = ?
            """, userId)));
    }

    @GetMapping("/court/{court_id}")
    ResponseEntity<Object> byCourt(@PathVariable("court_id") String courtId) {
        return run("Error getting booking by court id",
            () -> ResponseEntity.ok(db.rows("SELECT * FROM bookings WHERE court_id = ?", courtId)));
    }

    @PutMapping("/{id}/update-status")
    ResponseEntity<Object> updateStatus(@PathVariable("id") String id, @RequestBody Map<String, Object> body) {
        String error = "Error updating booking status";
        if (!body.containsKey("status")) {
            return message(500, error);
        }
        return run(error, () -> {
            Object status = body.get("status");
            if ("rejected".equals(status)) {
                db.update("DELETE FROM bookings WHERE id = ?", id);
                return message(200, "Booking rejected and deleted successfully");
            }
            db.update("UPDATE bookings SET status = ? WHERE id = ?", status, id);
            return message(200, "Booking status updated successfully");
        });
    }

    @GetMapping("/user/{user_id}")
    ResponseEntity<Object> byUser(@PathVariable("user_id") String userId) {
        return run("Error getting booking by user id",
            () -> ResponseEntity.ok(db.rows(SELECT_WITH_CUSTOMER_AND_OWNER + " WHERE b.user_id = ?", userId)));
    }

    @GetMapping("/userCourts/{user_id}")
    ResponseEntity<Object> byCourtOwner(@PathVariable("user_id") String userId) {
        return run("Error getting booking by user id",
            () -> ResponseEntity.ok(db.rows(SELECT_WITH_CUSTOMER_AND_OWNER + " WHERE c.id_users = ?", userId)));
    }

    @GetMapping("/{id}")
    ResponseEntity<Object> byId(@PathVariable("id") String id) {
        return run("Error getting booking by ID", () -> {
            List<Map<String, Object>> rows = db.rows("""
                SELECT b.*, c.name AS court_name, customer.username AS user_name, owner.username AS owner_name
                FROM bookings b
                INNER JOIN courts c ON b.court_id = c.id
                INNER JOIN users customer ON b.user_id = customer.id
                INNER JOIN users owner ON c.id_users = owner.id
                WHERE b.id = ?
                """, id);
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
}
