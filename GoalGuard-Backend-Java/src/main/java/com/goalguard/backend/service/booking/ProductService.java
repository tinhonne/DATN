package com.goalguard.backend.service.booking;

import com.goalguard.backend.dto.request.booking.CreateProductRequest;
import com.goalguard.backend.dto.request.booking.UpdateProductRequest;
import org.springframework.http.ResponseEntity;

public interface ProductService {
    ResponseEntity<Object> all();

    ResponseEntity<Object> find(String id);

    ResponseEntity<Object> byUser(String id);

    ResponseEntity<Object> search(String keyword);

    ResponseEntity<Object> add(CreateProductRequest body);

    ResponseEntity<Object> update(String id, UpdateProductRequest body);

    ResponseEntity<Object> delete(String id);
}
