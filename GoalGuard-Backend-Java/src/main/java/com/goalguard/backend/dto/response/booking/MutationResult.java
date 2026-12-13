package com.goalguard.backend.dto.response.booking;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

public final class MutationResult {
    private final Object id;
    private final Map<String, Object> attributes;

    public MutationResult(Object id, Map<String, Object> attributes) {
        this.id = id;
        this.attributes = attributes;
    }

    @JsonProperty("id")
    public Object id() {
        return id;
    }

    @JsonAnyGetter
    public Map<String, Object> attributes() {
        return attributes;
    }
}
