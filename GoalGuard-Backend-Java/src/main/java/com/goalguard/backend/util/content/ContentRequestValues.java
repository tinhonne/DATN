package com.goalguard.backend.util.content;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.dao.DataIntegrityViolationException;

public final class ContentRequestValues {
    private ContentRequestValues() {}

    public static String text(JsonNode value) {
        if (value == null || value.isNull()) {
            return null;
        }
        if (value.isValueNode()) {
            return value.asText();
        }
        throw new DataIntegrityViolationException("Expected a scalar field");
    }

    public static Integer integer(JsonNode value) {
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

    public static boolean hasValue(JsonNode value) {
        return value != null && !value.isNull()
            && !(value.isTextual() && value.textValue().isEmpty())
            && !(value.isNumber() && value.doubleValue() == 0)
            && !(value.isBoolean() && !value.booleanValue());
    }
}
