package com.goalguard.backend.content;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.dao.DataIntegrityViolationException;

final class ContentRequestValues {
    private ContentRequestValues() {}

    static String text(JsonNode value) {
        if (value == null || value.isNull()) {
            return null;
        }
        if (value.isValueNode()) {
            return value.asText();
        }
        throw new DataIntegrityViolationException("Expected a scalar field");
    }

    static Integer integer(JsonNode value) {
        if (value == null || value.isNull()) {
            return null;
        }
        if (value.isBoolean()) {
            return value.booleanValue() ? 1 : 0;
        }
        try {
            return new BigDecimal(text(value).strip()).setScale(0, RoundingMode.HALF_UP).intValueExact();
        } catch (ArithmeticException | NumberFormatException exception) {
            throw new DataIntegrityViolationException("Expected an integer field", exception);
        }
    }

    static boolean hasValue(JsonNode value) {
        return value != null && !value.isNull()
            && !(value.isTextual() && value.textValue().isEmpty())
            && !(value.isNumber() && value.doubleValue() == 0)
            && !(value.isBoolean() && !value.booleanValue());
    }
}
