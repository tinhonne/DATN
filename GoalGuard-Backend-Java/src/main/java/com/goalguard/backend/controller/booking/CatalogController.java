package com.goalguard.backend.controller.booking;

import com.goalguard.backend.base.response.BaseResponse;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.dto.request.booking.CreateCatalogRequest;
import com.goalguard.backend.dto.request.booking.UpdateCatalogRequest;
import com.goalguard.backend.service.booking.CatalogService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public class CatalogController {
    private final CatalogService service;

    @GetMapping({ApiRoutes.CATALOG_ALL, ApiRoutes.CATALOG_ALL_WITH_SLASH})
    ResponseEntity<BaseResponse<Object>> all(@PathVariable("catalog") String catalog) {
        return BaseResponse.httpSuccess(service.all(catalog));
    }

    @GetMapping(ApiRoutes.CATALOG_SEARCH)
    ResponseEntity<BaseResponse<Object>> search(@PathVariable("catalog") String catalog,
                                  @RequestParam(name = "keyword", required = false) String keyword) {
        return BaseResponse.httpSuccess(service.search(catalog, keyword));
    }

    @GetMapping(ApiRoutes.CATALOG_FIND)
    ResponseEntity<BaseResponse<Object>> find(@PathVariable("catalog") String catalog, @PathVariable("id") String id) {
        return BaseResponse.httpSuccess(service.find(catalog, id));
    }

    @PostMapping(ApiRoutes.CATALOG_ADD)
    ResponseEntity<BaseResponse<Object>> add(@PathVariable("catalog") String catalog, @Valid @RequestBody CreateCatalogRequest body) {
        return BaseResponse.httpSuccess(service.add(catalog, body));
    }

    @PutMapping(ApiRoutes.CATALOG_UPDATE)
    ResponseEntity<BaseResponse<Object>> update(@PathVariable("catalog") String catalog, @PathVariable("id") String id,
                                  @Valid @RequestBody UpdateCatalogRequest body) {
        return BaseResponse.httpSuccess(service.update(catalog, id, body));
    }

    @DeleteMapping(ApiRoutes.CATALOG_DELETE)
    ResponseEntity<BaseResponse<Object>> delete(@PathVariable("catalog") String catalog, @PathVariable("id") String id) {
        return BaseResponse.httpSuccess(service.delete(catalog, id));
    }
}
