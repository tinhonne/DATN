package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public abstract class BookingRequestFields {
    private final Map<String, Object> fields = new LinkedHashMap<>();

    public final Object get(String name) {
        return fields.get(name);
    }

    public final boolean containsKey(String name) {
        return fields.containsKey(name);
    }

    protected final void set(String name, Object value) {
        fields.put(name, value);
    }
    protected final boolean hasText(String name) {
        return get(name) instanceof String text && !text.isBlank();
    }

    protected final boolean positiveId(String name) {
        return integerInRange(name, 1, Integer.MAX_VALUE);
    }

    protected final boolean nonNegativeAmount(String name) {
        BigDecimal amount = decimal(name);
        return amount != null && amount.signum() >= 0;
    }

    protected final boolean integerInRange(String name, int minimum, int maximum) {
        BigDecimal value = decimal(name);
        if (value == null) {
            return false;
        }
        try {
            int number = value.intValueExact();
            return number >= minimum && number <= maximum;
        } catch (ArithmeticException exception) {
            return false;
        }
    }

    private BigDecimal decimal(String name) {
        Object value = get(name);
        if (!(value instanceof Number || value instanceof String)) {
            return null;
        }
        try {
            return new BigDecimal(value.toString().strip());
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    protected final String textValue(String name) {
        Object value = get(name);
        return value == null ? null : value.toString();
    }
}
