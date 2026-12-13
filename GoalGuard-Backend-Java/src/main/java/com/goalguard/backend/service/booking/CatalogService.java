package com.goalguard.backend.service.booking;

import org.springframework.http.ResponseEntity;
import com.goalguard.backend.dto.request.booking.CatalogRequest;

public interface CatalogService {
    ResponseEntity<Object> all(String catalog);

    ResponseEntity<Object> search(String catalog, String keyword);

    ResponseEntity<Object> find(String catalog, String id);

    ResponseEntity<Object> add(String catalog, CatalogRequest body);

    ResponseEntity<Object> update(String catalog, String id, CatalogRequest body);

    ResponseEntity<Object> delete(String catalog, String id);
}
