package com.goalguard.backend.controller.booking;

import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.dto.request.booking.CreateCatalogRequest;
import com.goalguard.backend.dto.request.booking.UpdateCatalogRequest;
import com.goalguard.backend.service.booking.CatalogService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class CatalogController {
    private final CatalogService service;

    CatalogController(CatalogService service) {
        this.service = service;
    }

    @GetMapping({ApiRoutes.CATALOG_ALL, ApiRoutes.CATALOG_ALL_WITH_SLASH})
    ResponseEntity<Object> all(@PathVariable("catalog") String catalog) {
        return service.all(catalog);
    }

    @GetMapping(ApiRoutes.CATALOG_SEARCH)
    ResponseEntity<Object> search(@PathVariable("catalog") String catalog,
                                  @RequestParam(name = "keyword", required = false) String keyword) {
        return service.search(catalog, keyword);
    }

    @GetMapping(ApiRoutes.CATALOG_FIND)
    ResponseEntity<Object> find(@PathVariable("catalog") String catalog, @PathVariable("id") String id) {
        return service.find(catalog, id);
    }

    @PostMapping(ApiRoutes.CATALOG_ADD)
    ResponseEntity<Object> add(@PathVariable("catalog") String catalog, @Valid @RequestBody CreateCatalogRequest body) {
        return service.add(catalog, body);
    }

    @PutMapping(ApiRoutes.CATALOG_UPDATE)
    ResponseEntity<Object> update(@PathVariable("catalog") String catalog, @PathVariable("id") String id,
                                  @Valid @RequestBody UpdateCatalogRequest body) {
        return service.update(catalog, id, body);
    }

    @DeleteMapping(ApiRoutes.CATALOG_DELETE)
    ResponseEntity<Object> delete(@PathVariable("catalog") String catalog, @PathVariable("id") String id) {
        return service.delete(catalog, id);
    }
}
