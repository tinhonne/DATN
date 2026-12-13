package com.goalguard.backend.service.impl.booking;

import com.goalguard.backend.dto.request.booking.CreateCatalogRequest;
import com.goalguard.backend.dto.request.booking.UpdateCatalogRequest;
import com.goalguard.backend.repository.booking.BookingEntityRepository;
import com.goalguard.backend.repository.booking.BookingRepository;
import com.goalguard.backend.service.booking.CatalogService;
import java.sql.SQLException;
import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import static com.goalguard.backend.service.impl.booking.BookingResponses.*;

@Service
public class CatalogServiceImpl implements CatalogService {
    private final BookingRepository db;
    private final BookingEntityRepository entities;

    CatalogServiceImpl(BookingRepository db, BookingEntityRepository entities) {
        this.db = db;
        this.entities = entities;
    }

    @Override
    public ResponseEntity<Object> all(String catalog) {
        Catalog item = Catalog.fromPath(catalog);
        return run("Error getting " + item.plural, () -> ResponseEntity.ok(db.catalogs(item.table)));
    }

    @Override
    public ResponseEntity<Object> search(String catalog, String keyword) {
        Catalog item = Catalog.fromPath(catalog);
        return run("Error searching " + item.plural, () -> {
            if (item != Catalog.PRODUCT_TYPES && (keyword == null || keyword.isEmpty())) {
                return ResponseEntity.ok(db.catalogs(item.table));
            }
            String searchValue = keyword == null ? "undefined" : keyword;
            return ResponseEntity.ok(db.searchCatalog(item.table, item.column,
                "%" + searchValue + "%"));
        });
    }

    @Override
    public ResponseEntity<Object> find(String catalog, String id) {
        Catalog item = Catalog.fromPath(catalog);
        return run("Error getting " + item.singular,
            () -> first(db.catalogById(item.table, id), item.notFound));
    }

    @Override
    public ResponseEntity<Object> add(String catalog, CreateCatalogRequest body) {
        Catalog item = Catalog.fromPath(catalog);
        String error = "Error adding " + item.singular;
        String name = item == Catalog.FIELD_TYPES ? body.type() : body.name();
        if (name == null) {
            return message(400, "Thiếu tên danh mục");
        }
        return run(error, () -> {
            if (db.catalogNameExists(item.table, item.column, name, null)) {
                return message(200, item.duplicate);
            }
            int id = entities.createCatalog(item.table, name, body.status());
            return ResponseEntity.ok(echo(id, Map.of(item.column, name, "status", body.status())));
        });
    }

    @Override
    public ResponseEntity<Object> update(String catalog, String id, UpdateCatalogRequest body) {
        Catalog item = Catalog.fromPath(catalog);
        String error = "Error updating " + item.singular;
        String name = item == Catalog.FIELD_TYPES ? body.type() : body.name();
        if (name == null) {
            return message(400, "Thiếu tên danh mục");
        }
        return run(error, () -> {
            if (db.catalogNameExists(item.table, item.column, name, id)) {
                return message(200, item.duplicate);
            }
            db.updateCatalog(item.table, item.column, id, name);
            return ResponseEntity.ok(echo(id, Map.of(item.column, name)));
        });
    }

    @Override
    public ResponseEntity<Object> delete(String catalog, String id) {
        Catalog item = Catalog.fromPath(catalog);
        return run(item.deleteError, () -> {
            try {
                db.deleteCatalog(item.table, id);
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

        static Catalog fromPath(String path) {
            return valueOf(path.replace('-', '_').toUpperCase(java.util.Locale.ROOT));
        }
    }
}
