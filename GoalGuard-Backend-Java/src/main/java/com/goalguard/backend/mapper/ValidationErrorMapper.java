package com.goalguard.backend.mapper;

import com.goalguard.backend.dto.response.ValidationErrorResponse;
import com.goalguard.backend.dto.response.ValidationErrorResponse.ValidationError;
import jakarta.validation.ConstraintViolation;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;

@Component
public class ValidationErrorMapper {
    private static final Set<String> PARAMETERS = Set.of("min", "max", "value", "integer", "fraction");

    public ValidationErrorResponse map(List<ObjectError> errors) {
        return new ValidationErrorResponse(errors.stream().map(this::map).toList());
    }

    private ValidationError map(ObjectError error) {
        String field = error instanceof FieldError fieldError ? fieldError.getField() : null;
        Map<String, Object> params = new LinkedHashMap<>();
        if (error.contains(ConstraintViolation.class)) {
            ConstraintViolation<?> violation = error.unwrap(ConstraintViolation.class);
            violation.getConstraintDescriptor().getAttributes().forEach((name, value) -> {
                if (PARAMETERS.contains(name)) {
                    params.put(name, value);
                }
            });
        }
        String reason = error.getCode() == null ? "INVALID_INPUT"
            : error.getCode().replaceAll("([a-z])([A-Z])", "$1_$2").toUpperCase(Locale.ROOT);
        return new ValidationError(field, reason, error.getDefaultMessage(), params);
    }
}
