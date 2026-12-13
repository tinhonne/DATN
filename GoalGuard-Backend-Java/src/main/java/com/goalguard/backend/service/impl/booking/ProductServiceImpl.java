package com.goalguard.backend.service.impl.booking;

import com.goalguard.backend.service.booking.ProductService;
import com.goalguard.backend.repository.booking.BookingRepository;
import com.goalguard.backend.repository.booking.BookingEntityRepository;

import com.goalguard.backend.dto.request.booking.ProductRequest;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import static com.goalguard.backend.service.impl.booking.BookingResponses.*;

@Service
public class ProductServiceImpl implements ProductService {
    private static final String DUPLICATE_NAME = "Tên dịch vụ đã tồn tại";
    private final BookingRepository db;
    private final BookingEntityRepository entities;

    ProductServiceImpl(BookingRepository db, BookingEntityRepository entities) {
        this.db = db;
        this.entities = entities;
    }

    @Override
    public ResponseEntity<Object> all() {
        return run("Error getting products", () -> ResponseEntity.ok(db.products()));
    }

    @Override
    public ResponseEntity<Object> find(String id) {
        return run("Error getting product",
            () -> first(db.productById(id), "Product not found"));
    }

    @Override
    public ResponseEntity<Object> byUser(String id) {
        return run("Error getting products by user id",
            () -> ResponseEntity.ok(db.productsByUser(id)));
    }

    @Override
    public ResponseEntity<Object> search(String keyword) {
        String search = keyword == null ? "undefined" : keyword;
        return run("Error searching products",
            () -> ResponseEntity.ok(db.searchProducts("%" + search + "%")));
    }

    @Override
    public ResponseEntity<Object> add(ProductRequest body) {
        return run("Error adding product", () -> {
            Object name = body.get("name");
            if (db.productNameExists(name, null)) {
                return message(200, DUPLICATE_NAME);
            }
            int id = entities.createProduct(name, body.get("price"), body.get("quantity"), body.get("status"),
                body.get("itemStatus"), body.get("id_product_type"), body.get("id_users"), body.get("image"));
            return ResponseEntity.ok(echo(id, fields(body, "name", "price", "quantity", "status", "itemStatus",
                "id_product_type", "id_users", "image")));
        });
    }

    @Override
    public ResponseEntity<Object> update(String id, ProductRequest body) {
        return run("Error updating product", () -> {
            List<Map<String, Object>> rows = db.productColumns(id);
            if (rows.isEmpty()) {
                return message(404, "Product not found");
            }
            if (body.containsKey("name") && db.productNameExists(body.get("name"), id)) {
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
            db.updateProduct(id, changes);
            return ResponseEntity.ok(echo(id, changes));
        });
    }

    @Override
    public ResponseEntity<Object> delete(String id) {
        return run("Error deleting product", () -> {
            db.deleteProduct(id);
            return message(200, "Product deleted successfully");
        });
    }
}
