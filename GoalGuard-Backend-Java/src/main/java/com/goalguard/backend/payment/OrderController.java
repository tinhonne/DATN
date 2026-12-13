package com.goalguard.backend.payment;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
class OrderController {
    private static final Set<String> STATUSES = Set.of("pending", "approved", "final", "rejected");
    private final JdbcTemplate jdbc;

    OrderController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @PostMapping("/place-order")
    ResponseEntity<?> placeOrder(@RequestBody OrderRequest request) {
        if (!positive(request.userId()) || !positive(request.courtId()) || !positive(request.productId())
                || request.quantity() == null || request.quantity() <= 0) {
            return message(HttpStatus.BAD_REQUEST, "Thiếu dữ liệu");
        }

        List<BigDecimal> unitPrices = jdbc.query("""
                SELECT price FROM products WHERE id = ?
                """, (row, index) -> row.getBigDecimal(1), request.productId());
        if (unitPrices.isEmpty()) {
            return message(HttpStatus.BAD_REQUEST, "Sản phẩm không tồn tại");
        }

        BigDecimal total = unitPrices.get(0).multiply(BigDecimal.valueOf(request.quantity()));
        if (request.totalPrice() == null || total.compareTo(request.totalPrice()) != 0) {
            return message(HttpStatus.BAD_REQUEST, "Giá sản phẩm đã thay đổi");
        }

        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO orders (user_id, court_id, product_id, quantity, total_price, payment_method)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, request.userId());
            statement.setLong(2, request.courtId());
            statement.setLong(3, request.productId());
            statement.setInt(4, request.quantity());
            statement.setBigDecimal(5, total);
            statement.setString(6, request.paymentMethod());
            return statement;
        }, keys);
        Number orderId = keys.getKey();
        if (orderId == null) {
            return message(HttpStatus.INTERNAL_SERVER_ERROR, "Lỗi đặt dịch vụ");
        }
        return ResponseEntity.ok(Map.of("message", "Đặt dịch vụ thành công", "orderId", orderId));
    }

    @GetMapping("/order-history/{userId}")
    List<Map<String, Object>> orderHistory(@PathVariable long userId) {
        return orderRows("""
                SELECT o.*, c.name AS court_name, p.name AS product_name
                FROM orders o
                LEFT JOIN courts c ON o.court_id = c.id
                LEFT JOIN products p ON o.product_id = p.id
                WHERE o.user_id = ?
                ORDER BY o.id DESC
                """, userId);
    }

    @GetMapping("/user/{userId}")
    List<Map<String, Object>> ordersByOwner(@PathVariable long userId) {
        return orderRows("""
                SELECT o.*, u.username AS user_name, u.phone, p.name AS product_name
                FROM orders o
                JOIN courts c ON o.court_id = c.id
                JOIN users u ON o.user_id = u.id
                JOIN products p ON o.product_id = p.id
                WHERE c.id_users = ?
                ORDER BY o.created_at DESC
                """, userId);
    }

    @GetMapping("/{id}")
    ResponseEntity<?> orderById(@PathVariable long id) {
        List<Map<String, Object>> orders = orderRows("SELECT * FROM orders WHERE id = ?", id);
        if (orders.isEmpty()) {
            return message(HttpStatus.NOT_FOUND, "Order not found");
        }
        return ResponseEntity.ok(orders.get(0));
    }

    @PutMapping("/{id}/update-status")
    ResponseEntity<Map<String, Boolean>> updateStatus(@PathVariable long id, @RequestBody StatusRequest request) {
        if (request.status() == null || !STATUSES.contains(request.status())) {
            return ResponseEntity.badRequest().body(Map.of("success", false));
        }
        int updated = jdbc.update("UPDATE orders SET status = ? WHERE id = ?", request.status(), id);
        return ResponseEntity.ok(Map.of("success", updated == 1));
    }

    private List<Map<String, Object>> orderRows(String query, long id) {
        List<Map<String, Object>> rows = jdbc.queryForList(query, id);
        for (Map<String, Object> row : rows) {
            if (row.get("total_price") instanceof BigDecimal price) {
                row.put("total_price", price.toPlainString());
            }
            if (row.get("created_at") instanceof Timestamp createdAt) {
                row.put("created_at", createdAt.toInstant().toString());
            }
        }
        return rows;
    }

    private static boolean positive(Long value) {
        return value != null && value > 0;
    }

    private static ResponseEntity<Map<String, String>> message(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }

    record OrderRequest(Long userId, Long courtId, Long productId, Integer quantity, BigDecimal totalPrice,
                        String paymentMethod) {}

    record StatusRequest(String status) {}
}
