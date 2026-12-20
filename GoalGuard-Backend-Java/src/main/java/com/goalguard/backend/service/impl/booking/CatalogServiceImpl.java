package com.goalguard.backend.service.impl.booking;

import com.goalguard.backend.exception.AppException;
import com.goalguard.backend.exception.error.CommonError;
import com.goalguard.backend.exception.error.BookingError;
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
        return ResponseEntity.ok(db.catalogs(item.table));
    }

    @Override
    public ResponseEntity<Object> search(String catalog, String keyword) {
        Catalog item = Catalog.fromPath(catalog);
        if (item != Catalog.PRODUCT_TYPES && (keyword == null || keyword.isEmpty())) {
            return ResponseEntity.ok(db.catalogs(item.table));
        }
        String searchValue = keyword == null ? "undefined" : keyword;
        return ResponseEntity.ok(db.searchCatalog(item.table, item.column,
            "%" + searchValue + "%"));
    }

    @Override
    public ResponseEntity<Object> find(String catalog, String id) {
        Catalog item = Catalog.fromPath(catalog);
        return first(db.catalogById(item.table, id), BookingError.CATALOG_NOT_FOUND);
    }

    @Override
    public ResponseEntity<Object> add(String catalog, CreateCatalogRequest body) {
        Catalog item = Catalog.fromPath(catalog);
        String name = item == Catalog.FIELD_TYPES ? body.type() : body.name();
        if (name == null) {
            throw new AppException(CommonError.INVALID_INPUT);
        }
        if (db.catalogNameExists(item.table, item.column, name, null)) {
            throw new AppException(BookingError.CATALOG_EXISTED);
        }
        int id = entities.createCatalog(item.table, name, body.status());
        return ResponseEntity.ok(echo(id, Map.of(item.column, name, "status", body.status())));
    }

    @Override
    public ResponseEntity<Object> update(String catalog, String id, UpdateCatalogRequest body) {
        Catalog item = Catalog.fromPath(catalog);
        String name = item == Catalog.FIELD_TYPES ? body.type() : body.name();
        if (name == null) {
            throw new AppException(CommonError.INVALID_INPUT);
        }
        if (db.catalogNameExists(item.table, item.column, name, id)) {
            throw new AppException(BookingError.CATALOG_EXISTED);
        }
        db.updateCatalog(item.table, item.column, id, name);
        return ResponseEntity.ok(echo(id, Map.of(item.column, name)));
    }

    @Override
    public ResponseEntity<Object> delete(String catalog, String id) {
        Catalog item = Catalog.fromPath(catalog);
        try {
            db.deleteCatalog(item.table, id);
            return message(200, item.deleted);
        } catch (DataAccessException failure) {
            if (failure.getMostSpecificCause() instanceof SQLException sql && sql.getErrorCode() == 1451) {
                throw new AppException(BookingError.CATALOG_IN_USE);
            }
            throw failure;
        }
    }

    private enum Catalog {
        AREAS("areas", "name", "Khu vực đã được xóa thành công"),
        FIELD_TYPES("field_types", "type", "Field type deleted successfully"),
        PRODUCT_TYPES("product_types", "name", "Product type deleted successfully");

        final String table;
        final String column;
        final String deleted;

        Catalog(String table, String column, String deleted) {
            this.table = table;
            this.column = column;
            this.deleted = deleted;
        }

        static Catalog fromPath(String path) {
            return valueOf(path.replace('-', '_').toUpperCase(java.util.Locale.ROOT));
        }
    }
}
