package com.goalguard.backend.controller.booking;

import com.goalguard.backend.dto.request.CreateRequest;
import com.goalguard.backend.dto.request.booking.ProductRequest;
import com.goalguard.backend.service.booking.ProductService;
import jakarta.validation.Valid;
import jakarta.validation.groups.Default;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductService service;

    ProductController(ProductService service) {
        this.service = service;
    }

    @GetMapping({"", "/"})
    ResponseEntity<Object> all() {
        return service.all();
    }

    @GetMapping("/{id}")
    ResponseEntity<Object> find(@PathVariable("id") String id) {
        return service.find(id);
    }

    @GetMapping("/user/{id}")
    ResponseEntity<Object> byUser(@PathVariable("id") String id) {
        return service.byUser(id);
    }

    @GetMapping("/search")
    ResponseEntity<Object> search(@RequestParam(name = "keyword", required = false) String keyword) {
        return service.search(keyword);
    }

    @PostMapping("/add")
    ResponseEntity<Object> add(@Validated({Default.class, CreateRequest.class}) @RequestBody ProductRequest body) {
        return service.add(body);
    }

    @PutMapping("/update/{id}")
    ResponseEntity<Object> update(@PathVariable("id") String id, @Valid @RequestBody ProductRequest body) {
        return service.update(id, body);
    }

    @DeleteMapping("/delete/{id}")
    ResponseEntity<Object> delete(@PathVariable("id") String id) {
        return service.delete(id);
    }
}
