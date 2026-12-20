package com.goalguard.backend.controller.booking;

import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.dto.request.booking.CreateProductRequest;
import com.goalguard.backend.dto.request.booking.UpdateProductRequest;
import com.goalguard.backend.service.booking.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class ProductController {
    private final ProductService service;

    ProductController(ProductService service) {
        this.service = service;
    }

    @GetMapping({ApiRoutes.PRODUCT_ALL, ApiRoutes.PRODUCT_ALL_WITH_SLASH})
    ResponseEntity<Object> all() {
        return service.all();
    }

    @GetMapping(ApiRoutes.PRODUCT_FIND)
    ResponseEntity<Object> find(@PathVariable("id") String id) {
        return service.find(id);
    }

    @GetMapping(ApiRoutes.PRODUCT_BY_USER)
    ResponseEntity<Object> byUser(@PathVariable("id") String id) {
        return service.byUser(id);
    }

    @GetMapping(ApiRoutes.PRODUCT_SEARCH)
    ResponseEntity<Object> search(@RequestParam(name = "keyword", required = false) String keyword) {
        return service.search(keyword);
    }

    @PostMapping(ApiRoutes.PRODUCT_ADD)
    ResponseEntity<Object> add(@Valid @RequestBody CreateProductRequest body) {
        return service.add(body);
    }

    @PutMapping(ApiRoutes.PRODUCT_UPDATE)
    ResponseEntity<Object> update(@PathVariable("id") String id, @Valid @RequestBody UpdateProductRequest body) {
        return service.update(id, body);
    }

    @DeleteMapping(ApiRoutes.PRODUCT_DELETE)
    ResponseEntity<Object> delete(@PathVariable("id") String id) {
        return service.delete(id);
    }
}
