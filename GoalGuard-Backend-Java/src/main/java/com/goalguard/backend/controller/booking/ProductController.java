package com.goalguard.backend.controller.booking;

import com.goalguard.backend.base.response.BaseResponse;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.dto.request.booking.CreateProductRequest;
import com.goalguard.backend.dto.request.booking.UpdateProductRequest;
import com.goalguard.backend.service.booking.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public class ProductController {
    private final ProductService service;

    @GetMapping({ApiRoutes.PRODUCT_ALL, ApiRoutes.PRODUCT_ALL_WITH_SLASH})
    ResponseEntity<BaseResponse<Object>> all() {
        return BaseResponse.httpSuccess(service.all());
    }

    @GetMapping(ApiRoutes.PRODUCT_FIND)
    ResponseEntity<BaseResponse<Object>> find(@PathVariable("id") String id) {
        return BaseResponse.httpSuccess(service.find(id));
    }

    @GetMapping(ApiRoutes.PRODUCT_BY_USER)
    ResponseEntity<BaseResponse<Object>> byUser(@PathVariable("id") String id) {
        return BaseResponse.httpSuccess(service.byUser(id));
    }

    @GetMapping(ApiRoutes.PRODUCT_SEARCH)
    ResponseEntity<BaseResponse<Object>> search(@RequestParam(name = "keyword", required = false) String keyword) {
        return BaseResponse.httpSuccess(service.search(keyword));
    }

    @PostMapping(ApiRoutes.PRODUCT_ADD)
    ResponseEntity<BaseResponse<Object>> add(@Valid @RequestBody CreateProductRequest body) {
        return BaseResponse.httpSuccess(service.add(body));
    }

    @PutMapping(ApiRoutes.PRODUCT_UPDATE)
    ResponseEntity<BaseResponse<Object>> update(@PathVariable("id") String id, @Valid @RequestBody UpdateProductRequest body) {
        return BaseResponse.httpSuccess(service.update(id, body));
    }

    @DeleteMapping(ApiRoutes.PRODUCT_DELETE)
    ResponseEntity<BaseResponse<Object>> delete(@PathVariable("id") String id) {
        return BaseResponse.httpSuccess(service.delete(id));
    }
}
