package com.goalguard.backend.service.impl.booking;

import com.goalguard.backend.dto.response.booking.Message;
import com.goalguard.backend.dto.response.booking.MutationResult;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;


final class BookingResponses {
    private static final Logger LOGGER = LoggerFactory.getLogger(BookingResponses.class);

    private BookingResponses() {
    }

    static MutationResult echo(Object id, Map<String, Object> fields) {
        return new MutationResult(id, fields);
    }

    static Map<String, Object> fields(Object... pairs) {
        Map<String, Object> fields = new LinkedHashMap<>();
        for (int index = 0; index < pairs.length; index += 2) {
            if (pairs[index + 1] != null) {
                fields.put((String) pairs[index], pairs[index + 1]);
            }
        }
        return fields;
    }

    static void putIfSupplied(Map<String, Object> fields, String name, boolean supplied, Object value) {
        if (supplied) {
            fields.put(name, value);
        }
    }

    static ResponseEntity<Object> run(String error, Supplier<ResponseEntity<Object>> action) {
        try {
            return action.get();
        } catch (DataAccessException failure) {
            LOGGER.warn("{} ({})", error, failure.getClass().getSimpleName());
            return message(500, error);
        }
    }

    static ResponseEntity<Object> message(int status, String message) {
        return ResponseEntity.status(status).body(new Message(message));
    }

    static ResponseEntity<Object> first(List<Map<String, Object>> rows, String notFound) {
        return rows.isEmpty() ? message(404, notFound) : ResponseEntity.ok(rows.get(0));
    }

    static boolean sameValue(Object first, Object second) {
        if (first instanceof Number a && second instanceof Number b) {
            return new BigDecimal(a.toString()).compareTo(new BigDecimal(b.toString())) == 0;
        }
        return java.util.Objects.equals(first, second);
    }
}
