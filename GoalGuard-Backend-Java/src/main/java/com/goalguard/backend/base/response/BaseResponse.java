package com.goalguard.backend.base.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import org.springframework.http.ResponseEntity;

import com.goalguard.backend.exception.ErrorDefinition;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@JsonInclude(JsonInclude.Include.ALWAYS)
@AllArgsConstructor
public class BaseResponse<T> {

    private final String code;
    private final String message;
    private final T result;

    public static <T> BaseResponse<T> success(T result) {
        return success("Thành công", result);
    }

    public static <T> BaseResponse<T> success(String message, T result) {
        return new BaseResponse<>("SUCCESS", message, result);
    }

    // Preserve the HTTP status and headers when adapting an existing success response.
    public static <T> ResponseEntity<BaseResponse<T>> httpSuccess(ResponseEntity<T> response) {
        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new IllegalArgumentException("Expected a successful HTTP response");
        }
        return ResponseEntity.status(response.getStatusCode())
            .headers(response.getHeaders())
            .body(success(response.getBody()));
    }

    public static <T> BaseResponse<T> error(ErrorDefinition error, T result) {
        return new BaseResponse<>(error.getCode(), error.getMessage(), result);
    }
}
