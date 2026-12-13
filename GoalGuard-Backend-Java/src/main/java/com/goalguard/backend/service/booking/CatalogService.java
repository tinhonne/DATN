package com.goalguard.backend.service.booking;

import com.goalguard.backend.dto.request.booking.CreateCatalogRequest;
import com.goalguard.backend.dto.request.booking.UpdateCatalogRequest;
import org.springframework.http.ResponseEntity;

public interface CatalogService {
    ResponseEntity<Object> all(String catalog);

    ResponseEntity<Object> search(String catalog, String keyword);

    ResponseEntity<Object> find(String catalog, String id);

    ResponseEntity<Object> add(String catalog, CreateCatalogRequest body);

    ResponseEntity<Object> update(String catalog, String id, UpdateCatalogRequest body);

    ResponseEntity<Object> delete(String catalog, String id);
}
