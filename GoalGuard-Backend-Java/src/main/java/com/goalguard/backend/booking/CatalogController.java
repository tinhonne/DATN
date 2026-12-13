package com.goalguard.backend.booking;

import java.sql.SQLException;
import java.util.Map;

import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static com.goalguard.backend.booking.BookingJdbc.*;

@RestController
@RequestMapping("/api/{catalog:areas|field-types|product-types}")
class CatalogController {
    private final BookingJdbc db;

    CatalogController(BookingJdbc db) {
        this.db = db;
    }

    @GetMapping({"", "/"})
    ResponseEntity<Object> all(@PathVariable("catalog") String catalog) {
        Catalog item = Catalog.fromPath(catalog);
        return run("Error getting " + item.plural, () -> ResponseEntity.ok(db.rows(item.selectAll())));
    }

    @GetMapping("/search")
    ResponseEntity<Object> search(@PathVariable("catalog") String catalog,
                                  @RequestParam(name = "keyword", required = false) String keyword) {
        Catalog item = Catalog.fromPath(catalog);
        return run("Error searching " + item.plural, () -> {
            if (item != Catalog.PRODUCT_TYPES && (keyword == null || keyword.isEmpty())) {
                return ResponseEntity.ok(db.rows(item.selectAll()));
            }
            String searchValue = keyword == null ? "undefined" : keyword;
            return ResponseEntity.ok(db.rows(item.selectAll() + " WHERE " + item.column + " LIKE ?",
                "%" + searchValue + "%"));
        });
    }

    @GetMapping("/{id}")
    ResponseEntity<Object> find(@PathVariable("catalog") String catalog, @PathVariable("id") String id) {
        Catalog item = Catalog.fromPath(catalog);
        return run("Error getting " + item.singular,
            () -> first(db.rows(item.selectAll() + " WHERE id = ?", id), item.notFound));
    }

    @PostMapping("/add")
    ResponseEntity<Object> add(@PathVariable("catalog") String catalog, @RequestBody Map<String, Object> body) {
        Catalog item = Catalog.fromPath(catalog);
        String error = "Error adding " + item.singular;
        if (!body.containsKey(item.column) || !body.containsKey("status")) {
            return message(500, error);
        }
        return run(error, () -> {
            Object name = body.get(item.column);
            if (db.nameExists(item.table, item.column, name, null)) {
                return message(200, item.duplicate);
            }
            Number id = db.insert("INSERT INTO " + item.table + " (" + item.column + ", status) VALUES (?, ?)",
                name, body.get("status"));
            return ResponseEntity.ok(echo(id, fields(body, item.column, "status")));
        });
    }

    @PutMapping("/update/{id}")
    ResponseEntity<Object> update(@PathVariable("catalog") String catalog, @PathVariable("id") String id,
                                  @RequestBody Map<String, Object> body) {
        Catalog item = Catalog.fromPath(catalog);
        String error = "Error updating " + item.singular;
        if (!body.containsKey(item.column)) {
            return message(500, error);
        }
        return run(error, () -> {
            Object name = body.get(item.column);
            if (db.nameExists(item.table, item.column, name, id)) {
                return message(200, item.duplicate);
            }
            db.update("UPDATE " + item.table + " SET " + item.column + " = ? WHERE id = ?", name, id);
            return ResponseEntity.ok(echo(id, fields(body, item.column)));
        });
    }

    @DeleteMapping("/delete/{id}")
    ResponseEntity<Object> delete(@PathVariable("catalog") String catalog, @PathVariable("id") String id) {
        Catalog item = Catalog.fromPath(catalog);
        return run(item.deleteError, () -> {
            try {
                db.update("DELETE FROM " + item.table + " WHERE id = ?", id);
                return message(200, item.deleted);
            } catch (DataAccessException failure) {
                if (failure.getMostSpecificCause() instanceof SQLException sql) {
                    if (item.deleteReferenced != null && sql.getErrorCode() == 1451) {
                        return message(200, item.deleteReferenced);
                    }
                    if (item == Catalog.AREAS && sql.getErrorCode() == 1146) {
                        return message(500, "Bảng không tồn tại");
                    }
                }
                throw failure;
            }
        });
    }

    private enum Catalog {
        AREAS("areas", "name", "area", "areas", "Area not found", "Tên khu vực đã tồn tại",
            "Khu vực đã được xóa thành công", "Không thể xóa khu vực do đang có hàng khác tham chiếu đến",
            "Lỗi khi xóa khu vực"),
        FIELD_TYPES("field_types", "type", "field type", "field types", "Field type not found",
            "Loại sân bóng đã tồn tại", "Field type deleted successfully",
            "Không thể xóa loại sân này vì đã có sân liên kết đến nó.", "Error deleting filed type"),
        PRODUCT_TYPES("product_types", "name", "product type", "product types", "Product type not found",
            "Loại hàng hóa đã tồn tại", "Product type deleted successfully", null, "Error deleting product type");

        final String table;
        final String column;
        final String singular;
        final String plural;
        final String notFound;
        final String duplicate;
        final String deleted;
        final String deleteReferenced;
        final String deleteError;

        Catalog(String table, String column, String singular, String plural, String notFound, String duplicate,
                String deleted, String deleteReferenced, String deleteError) {
            this.table = table;
            this.column = column;
            this.singular = singular;
            this.plural = plural;
            this.notFound = notFound;
            this.duplicate = duplicate;
            this.deleted = deleted;
            this.deleteReferenced = deleteReferenced;
            this.deleteError = deleteError;
        }

        String selectAll() {
            return "SELECT * FROM " + table;
        }

        static Catalog fromPath(String path) {
            return valueOf(path.replace('-', '_').toUpperCase(java.util.Locale.ROOT));
        }
    }
}
