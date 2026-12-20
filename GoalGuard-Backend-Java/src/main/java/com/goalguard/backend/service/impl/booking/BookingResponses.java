package com.goalguard.backend.service.impl.booking;

import com.goalguard.backend.exception.AppException;
import com.goalguard.backend.exception.ErrorDefinition;
import com.goalguard.backend.dto.response.booking.Message;
import com.goalguard.backend.dto.response.booking.MutationResult;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;

final class BookingResponses {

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

    static ResponseEntity<Object> message(int status, String message) {
        return ResponseEntity.status(status).body(new Message(message));
    }

    static ResponseEntity<Object> first(List<Map<String, Object>> rows, ErrorDefinition notFound) {
        if (rows.isEmpty()) {
            throw new AppException(notFound);
        }
        return ResponseEntity.ok(rows.get(0));
    }

    static boolean sameValue(Object first, Object second) {
        if (first instanceof Number a && second instanceof Number b) {
            return new BigDecimal(a.toString()).compareTo(new BigDecimal(b.toString())) == 0;
        }
        return java.util.Objects.equals(first, second);
    }
}
