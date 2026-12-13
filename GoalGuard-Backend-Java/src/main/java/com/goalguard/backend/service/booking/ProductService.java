package com.goalguard.backend.service.booking;

import org.springframework.http.ResponseEntity;
import com.goalguard.backend.dto.request.booking.ProductRequest;

public interface ProductService {
    ResponseEntity<Object> all();

    ResponseEntity<Object> find(String id);

    ResponseEntity<Object> byUser(String id);

    ResponseEntity<Object> search(String keyword);

    ResponseEntity<Object> add(ProductRequest body);

    ResponseEntity<Object> update(String id, ProductRequest body);

    ResponseEntity<Object> delete(String id);
}
