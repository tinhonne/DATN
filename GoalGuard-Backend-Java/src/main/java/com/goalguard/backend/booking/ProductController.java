package com.goalguard.backend.booking;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static com.goalguard.backend.booking.BookingJdbc.*;

@RestController
@RequestMapping("/api/products")
class ProductController {
    private static final String SELECT_PRODUCTS = """
        SELECT p.*, u.username AS user_name, pt.name AS product_type_name
        FROM products p
        INNER JOIN users u ON p.id_user = u.id
        INNER JOIN product_types pt ON p.id_product_type = pt.id
        """;
    private static final String DUPLICATE_NAME = "Tên dịch vụ đã tồn tại";
    private final BookingJdbc db;

    ProductController(BookingJdbc db) {
        this.db = db;
    }

    @GetMapping({"", "/"})
    ResponseEntity<Object> all() {
        return run("Error getting products", () -> ResponseEntity.ok(db.rows(SELECT_PRODUCTS)));
    }

    @GetMapping("/{id}")
    ResponseEntity<Object> find(@PathVariable("id") String id) {
        return run("Error getting product",
            () -> first(db.rows(SELECT_PRODUCTS + " WHERE p.id = ?", id), "Product not found"));
    }

    @GetMapping("/user/{id}")
    ResponseEntity<Object> byUser(@PathVariable("id") String id) {
        return run("Error getting products by user id",
            () -> ResponseEntity.ok(db.rows(SELECT_PRODUCTS + " WHERE p.id_user = ?", id)));
    }

    @GetMapping("/search")
    ResponseEntity<Object> search(@RequestParam(name = "keyword", required = false) String keyword) {
        String search = keyword == null ? "undefined" : keyword;
        return run("Error searching products",
            () -> ResponseEntity.ok(db.rows("SELECT * FROM products WHERE name LIKE ?", "%" + search + "%")));
    }

    @PostMapping("/add")
    ResponseEntity<Object> add(@RequestBody Map<String, Object> body) {
        return run("Error adding product", () -> {
            Object name = body.get("name");
            if (db.nameExists("products", "name", name, null)) {
                return message(200, DUPLICATE_NAME);
            }
            Number id = db.insert("""
                INSERT INTO products (name, price, quantity, status, item_status, id_product_type, id_user, image)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, name, body.get("price"), body.get("quantity"), body.get("status"), body.get("itemStatus"),
                body.get("id_product_type"), body.get("id_users"), body.get("image"));
            return ResponseEntity.ok(echo(id, fields(body, "name", "price", "quantity", "status", "itemStatus",
                "id_product_type", "id_users", "image")));
        });
    }

    @PutMapping("/update/{id}")
    ResponseEntity<Object> update(@PathVariable("id") String id, @RequestBody Map<String, Object> body) {
        return run("Error updating product", () -> {
            List<Map<String, Object>> rows = db.rows("SELECT * FROM products WHERE id = ?", id);
            if (rows.isEmpty()) {
                return message(404, "Product not found");
            }
            if (body.containsKey("name") && db.nameExists("products", "name", body.get("name"), id)) {
                return message(200, DUPLICATE_NAME);
            }

            Map<String, Object> changes = fields(body, "name", "price", "quantity", "status", "id_product_type",
                "id_user", "image");
            if (body.containsKey("itemStatus")) {
                changes.put("item_status", body.get("itemStatus"));
            }
            Map<String, Object> current = rows.get(0);
            changes.entrySet().removeIf(entry -> sameValue(entry.getValue(), current.get(entry.getKey())));

            if (changes.isEmpty()) {
                return message(400, "No fields to update");
            }
            db.updateColumns("products", id, changes);
            return ResponseEntity.ok(echo(id, changes));
        });
    }

    @DeleteMapping("/delete/{id}")
    ResponseEntity<Object> delete(@PathVariable("id") String id) {
        return run("Error deleting product", () -> {
            db.update("DELETE FROM products WHERE id = ?", id);
            return message(200, "Product deleted successfully");
        });
    }
}
