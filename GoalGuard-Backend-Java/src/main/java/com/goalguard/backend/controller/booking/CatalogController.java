package com.goalguard.backend.controller.booking;

import com.goalguard.backend.service.booking.CatalogService;

import com.goalguard.backend.dto.request.booking.CatalogRequest;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/{catalog:areas|field-types|product-types}")
public class CatalogController {
    private final CatalogService service;

    CatalogController(CatalogService service) {
        this.service = service;
    }

    @GetMapping({"", "/"})
    ResponseEntity<Object> all(@PathVariable("catalog") String catalog) {
        return service.all(catalog);
    }

    @GetMapping("/search")
    ResponseEntity<Object> search(@PathVariable("catalog") String catalog,
                                  @RequestParam(name = "keyword", required = false) String keyword) {
        return service.search(catalog, keyword);
    }

    @GetMapping("/{id}")
    ResponseEntity<Object> find(@PathVariable("catalog") String catalog, @PathVariable("id") String id) {
        return service.find(catalog, id);
    }

    @PostMapping("/add")
    ResponseEntity<Object> add(@PathVariable("catalog") String catalog, @RequestBody CatalogRequest body) {
        return service.add(catalog, body);
    }

    @PutMapping("/update/{id}")
    ResponseEntity<Object> update(@PathVariable("catalog") String catalog, @PathVariable("id") String id,
                                  @RequestBody CatalogRequest body) {
        return service.update(catalog, id, body);
    }

    @DeleteMapping("/delete/{id}")
    ResponseEntity<Object> delete(@PathVariable("catalog") String catalog, @PathVariable("id") String id) {
        return service.delete(catalog, id);
    }
}
