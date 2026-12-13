package com.goalguard.backend.booking;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.LinkedHashMap;
import java.util.Map;

final class BookingDtos {
    private BookingDtos() {
    }

    record Message(String message) {
    }

    record RuleResult(String message, boolean status) {
    }

    record ReviewCreated(String message, @JsonProperty("id_reviews") Number id) {
    }

    static final class MutationResult {
        private final Object id;
        private final Map<String, Object> attributes;

        MutationResult(Object id, Map<String, Object> attributes) {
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

    @JsonIgnoreProperties(ignoreUnknown = true)
    abstract static class Request {
        private final Map<String, Object> fields = new LinkedHashMap<>();

        final Object get(String name) {
            return fields.get(name);
        }

        final boolean containsKey(String name) {
            return fields.containsKey(name);
        }

        final void set(String name, Object value) {
            fields.put(name, value);
        }
    }

    static final class BookingRequest extends Request {
        @JsonProperty("user_id")
        void userId(Object value) {
            set("user_id", value);
        }

        @JsonProperty("court_id")
        void courtId(Object value) {
            set("court_id", value);
        }

        @JsonProperty("booking_date")
        void bookingDate(Object value) {
            set("booking_date", value);
        }

        @JsonProperty("start_time")
        void startTime(Object value) {
            set("start_time", value);
        }

        @JsonProperty("end_time")
        void endTime(Object value) {
            set("end_time", value);
        }

        @JsonProperty("payment_method")
        void paymentMethod(Object value) {
            set("payment_method", value);
        }
    }

    static final class BookingStatusRequest extends Request {
        @JsonProperty("status")
        void status(Object value) {
            set("status", value);
        }
    }

    static final class CatalogRequest extends Request {
        @JsonProperty("name")
        void name(Object value) {
            set("name", value);
        }

        @JsonProperty("type")
        void type(Object value) {
            set("type", value);
        }

        @JsonProperty("status")
        void status(Object value) {
            set("status", value);
        }
    }

    static final class CourtRequest extends Request {
        @JsonProperty("name")
        void name(Object value) {
            set("name", value);
        }

        @JsonProperty("id_areas")
        void idAreas(Object value) {
            set("id_areas", value);
        }

        @JsonProperty("id_field_types")
        void idFieldTypes(Object value) {
            set("id_field_types", value);
        }

        @JsonProperty("id_users")
        void idUsers(Object value) {
            set("id_users", value);
        }

        @JsonProperty("approval_status")
        void approvalStatus(Object value) {
            set("approval_status", value);
        }

        @JsonProperty("status")
        void status(Object value) {
            set("status", value);
        }

        @JsonProperty("price")
        void price(Object value) {
            set("price", value);
        }

        @JsonProperty("image")
        void image(Object value) {
            set("image", value);
        }

        @JsonProperty("description")
        void description(Object value) {
            set("description", value);
        }
    }

    static final class ProductRequest extends Request {
        @JsonProperty("name")
        void name(Object value) {
            set("name", value);
        }

        @JsonProperty("price")
        void price(Object value) {
            set("price", value);
        }

        @JsonProperty("quantity")
        void quantity(Object value) {
            set("quantity", value);
        }

        @JsonProperty("status")
        void status(Object value) {
            set("status", value);
        }

        @JsonProperty("itemStatus")
        void itemStatus(Object value) {
            set("itemStatus", value);
        }

        @JsonProperty("id_product_type")
        void idProductType(Object value) {
            set("id_product_type", value);
        }

        @JsonProperty("id_users")
        void idUsers(Object value) {
            set("id_users", value);
        }

        @JsonProperty("id_user")
        void idUser(Object value) {
            set("id_user", value);
        }

        @JsonProperty("image")
        void image(Object value) {
            set("image", value);
        }
    }

    static final class ResidenceRuleRequest extends Request {
        @JsonProperty("title")
        void title(Object value) {
            set("title", value);
        }

        @JsonProperty("content")
        void content(Object value) {
            set("content", value);
        }
    }

    static final class ReviewRequest extends Request {
        @JsonProperty("rating")
        void rating(Object value) {
            set("rating", value);
        }

        @JsonProperty("review_text")
        void reviewText(Object value) {
            set("review_text", value);
        }

        @JsonProperty("id_customer")
        void idCustomer(Object value) {
            set("id_customer", value);
        }

        @JsonProperty("id_courts")
        void idCourts(Object value) {
            set("id_courts", value);
        }
    }
}
