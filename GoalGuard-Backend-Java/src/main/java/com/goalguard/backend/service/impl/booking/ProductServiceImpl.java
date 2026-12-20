package com.goalguard.backend.service.impl.booking;

import com.goalguard.backend.exception.AppException;
import com.goalguard.backend.exception.error.CommonError;
import com.goalguard.backend.exception.error.BookingError;
import com.goalguard.backend.dto.request.booking.CreateProductRequest;
import com.goalguard.backend.dto.request.booking.UpdateProductRequest;
import com.goalguard.backend.repository.booking.BookingEntityRepository;
import com.goalguard.backend.repository.booking.BookingRepository;
import com.goalguard.backend.service.booking.ProductService;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import static com.goalguard.backend.service.impl.booking.BookingResponses.*;

@Service
public class ProductServiceImpl implements ProductService {
    private final BookingRepository db;
    private final BookingEntityRepository entities;

    ProductServiceImpl(BookingRepository db, BookingEntityRepository entities) {
        this.db = db;
        this.entities = entities;
    }

    @Override
    public ResponseEntity<Object> all() {
        return ResponseEntity.ok(db.products());
    }

    @Override
    public ResponseEntity<Object> find(String id) {
        return first(db.productById(id), BookingError.PRODUCT_NOT_FOUND);
    }

    @Override
    public ResponseEntity<Object> byUser(String id) {
        return ResponseEntity.ok(db.productsByUser(id));
    }

    @Override
    public ResponseEntity<Object> search(String keyword) {
        String search = keyword == null ? "undefined" : keyword;
        return ResponseEntity.ok(db.searchProducts("%" + search + "%"));
    }

    @Override
    public ResponseEntity<Object> add(CreateProductRequest body) {
        String name = body.name();
        if (db.productNameExists(name, null)) {
            throw new AppException(BookingError.PRODUCT_EXISTED);
        }
        int id = entities.createProduct(name, body.price(), body.quantity(), body.status(),
            body.itemStatus(), body.productTypeId(), body.userId(), body.image());
        return ResponseEntity.ok(echo(id, fields("name", name, "price", body.price(), "quantity", body.quantity(), "status", body.status(),
            "itemStatus", body.itemStatus(), "id_product_type", body.productTypeId(),
            "id_users", body.userId(), "image", body.image())));
    }

    @Override
    public ResponseEntity<Object> update(String id, UpdateProductRequest body) {
        List<Map<String, Object>> rows = db.productColumns(id);
        if (rows.isEmpty()) {
            throw new AppException(BookingError.PRODUCT_NOT_FOUND);
        }
        if (body.name() != null && db.productNameExists(body.name(), id)) {
            throw new AppException(BookingError.PRODUCT_EXISTED);
        }

        Map<String, Object> changes = fields("name", body.name(), "price", body.price(), "quantity", body.quantity());
        putIfSupplied(changes, "status", body.hasStatus(), body.status());
        putIfSupplied(changes, "id_product_type", body.hasProductTypeId(), body.productTypeId());
        putIfSupplied(changes, "id_user", body.hasUserId(), body.userId());
        putIfSupplied(changes, "image", body.hasImage(), body.image());
        putIfSupplied(changes, "item_status", body.hasItemStatus(), body.itemStatus());
        Map<String, Object> current = rows.get(0);
        changes.entrySet().removeIf(entry -> sameValue(entry.getValue(), current.get(entry.getKey())));

        if (changes.isEmpty()) {
            throw new AppException(CommonError.INVALID_INPUT);
        }
        db.updateProduct(id, changes);
        return ResponseEntity.ok(echo(id, changes));
    }

    @Override
    public ResponseEntity<Object> delete(String id) {
        db.deleteProduct(id);
        return message(200, "Product deleted successfully");
    }
}
