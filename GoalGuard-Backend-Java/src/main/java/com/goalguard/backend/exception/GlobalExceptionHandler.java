package com.goalguard.backend.exception;

import lombok.RequiredArgsConstructor;
import com.goalguard.backend.base.response.BaseResponse;
import com.goalguard.backend.exception.error.CommonError;
import com.goalguard.backend.exception.error.UploadError;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import com.goalguard.backend.mapper.ValidationErrorMapper;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private final ValidationErrorMapper validation;

    @ExceptionHandler(AppException.class)
    ResponseEntity<BaseResponse<?>> applicationError(AppException exception) {
        return error(exception.getErrorCode(), exception.getResult());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<BaseResponse<?>> invalidFields(MethodArgumentNotValidException exception) {
        return error(CommonError.INVALID_INPUT, validation.map(exception.getBindingResult().getAllErrors()));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
        MissingServletRequestParameterException.class, ConstraintViolationException.class,
        HandlerMethodValidationException.class, IllegalArgumentException.class})
    ResponseEntity<BaseResponse<?>> invalidInput() {
        return error(CommonError.INVALID_INPUT, null);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<BaseResponse<?>> uploadSizeExceeded() {
        return error(UploadError.UPLOAD_FILE_TOO_LARGE, null);
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    ResponseEntity<BaseResponse<?>> missingUploadPart(MissingServletRequestPartException exception) {
        return error("file".equals(exception.getRequestPartName())
            ? UploadError.UPLOAD_FILE_REQUIRED : CommonError.INVALID_INPUT, null);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    ResponseEntity<BaseResponse<?>> concurrentModification() {
        return error(CommonError.CONCURRENT_MODIFICATION, null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<BaseResponse<?>> conflict() {
        return error(CommonError.DATA_CONFLICT, null);
    }

    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    ResponseEntity<BaseResponse<?>> notFound() {
        return error(CommonError.RESOURCE_NOT_FOUND, null);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<BaseResponse<?>> unexpected(Exception exception) {
        if (exception instanceof ErrorResponse response && response.getStatusCode().is4xxClientError()) {
            return ResponseEntity.status(response.getStatusCode()).headers(response.getHeaders())
                .body(BaseResponse.error(CommonError.INVALID_INPUT, null));
        }
        LOG.error("Unhandled exception", exception);
        return error(CommonError.INTERNAL_SERVER_ERROR, null);
    }

    private ResponseEntity<BaseResponse<?>> error(ErrorDefinition error, Object result) {
        return ResponseEntity.status(error.getHttpStatus()).body(BaseResponse.error(error, result));
    }
}
