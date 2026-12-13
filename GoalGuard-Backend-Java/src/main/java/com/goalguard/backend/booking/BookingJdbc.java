package com.goalguard.backend.booking;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Types;
import java.time.format.DateTimeFormatterBuilder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Repository;

@Repository
class BookingJdbc {
    private static final Logger LOGGER = LoggerFactory.getLogger(BookingJdbc.class);
    private static final java.time.format.DateTimeFormatter ISO_MILLIS =
        new DateTimeFormatterBuilder().appendInstant(3).toFormatter();
    private final JdbcTemplate jdbc;

    BookingJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    List<Map<String, Object>> rows(String sql, Object... args) {
        return jdbc.query(sql, (rs, rowNumber) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            var metadata = rs.getMetaData();
            for (int column = 1; column <= metadata.getColumnCount(); column++) {
                Object value = switch (metadata.getColumnType(column)) {
                    case Types.DECIMAL, Types.NUMERIC, Types.TIME -> rs.getString(column);
                    case Types.DATE, Types.TIMESTAMP, Types.TIMESTAMP_WITH_TIMEZONE -> {
                        var timestamp = rs.getTimestamp(column);
                        yield timestamp == null ? null : ISO_MILLIS.format(timestamp.toInstant());
                    }
                    default -> rs.getObject(column);
                };
                row.put(metadata.getColumnLabel(column), value);
            }
            return row;
        }, args);
    }

    int update(String sql, Object... args) {
        return jdbc.update(sql, args);
    }

    Number insert(String sql, Object... args) {
        KeyHolder holder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < args.length; i++) {
                statement.setObject(i + 1, args[i]);
            }
            return statement;
        }, holder);
        Number key = holder.getKey();
        if (key == null) {
            throw new org.springframework.dao.DataRetrievalFailureException("No generated key returned");
        }
        return key;
    }

    boolean nameExists(String table, String column, Object name, String excludedId) {
        String sql = "SELECT id FROM " + table + " WHERE " + column + " = ?";
        if (excludedId == null) {
            return !rows(sql + " LIMIT 1", name).isEmpty();
        }
        return !rows(sql + " AND id <> ? LIMIT 1", name, excludedId).isEmpty();
    }

    void updateColumns(String table, String id, Map<String, Object> values) {
        String assignments = values.keySet().stream().map(column -> column + " = ?")
            .collect(Collectors.joining(", "));
        List<Object> arguments = new ArrayList<>(values.values());
        arguments.add(id);
        update("UPDATE " + table + " SET " + assignments + " WHERE id = ?", arguments.toArray());
    }

    static Map<String, Object> echo(Object id, Map<String, Object> fields) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", id);
        payload.putAll(fields);
        return payload;
    }

    static Map<String, Object> fields(Map<String, Object> body, String... names) {
        Map<String, Object> fields = new LinkedHashMap<>();
        for (String name : names) {
            if (body.containsKey(name)) {
                fields.put(name, body.get(name));
            }
        }
        return fields;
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
        return ResponseEntity.status(status).body(Map.of("message", message));
    }

    static ResponseEntity<Object> first(List<Map<String, Object>> rows, String notFound) {
        return rows.isEmpty() ? message(404, notFound) : ResponseEntity.ok(rows.get(0));
    }

    static boolean hasValue(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue() != 0;
        }
        return value != null && !Boolean.FALSE.equals(value) && !"".equals(value);
    }

    static boolean sameValue(Object first, Object second) {
        if (first instanceof Number a && second instanceof Number b) {
            return new BigDecimal(a.toString()).compareTo(new BigDecimal(b.toString())) == 0;
        }
        return java.util.Objects.equals(first, second);
    }
}
