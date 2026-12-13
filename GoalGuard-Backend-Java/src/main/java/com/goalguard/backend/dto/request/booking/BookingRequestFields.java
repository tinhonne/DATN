package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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
}
