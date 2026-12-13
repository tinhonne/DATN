package com.goalguard.backend.content;

import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
class TournamentRepository {
    private static final List<String> TOURNAMENT_FIELDS = List.of("name", "info", "teams", "matches",
        "group_count", "prizes", "status", "approval_status", "id_users", "image");
    private static final List<String> RESULT_FIELDS = List.of("tournament_id", "result_info", "image");
    private static final String JOINED_RESULTS = """
        SELECT tr.*, t.name AS tournament_name
        FROM tournament_results tr INNER JOIN tournaments t ON tr.tournament_id = t.id
        """;
    private final JdbcTemplate jdbc;

    TournamentRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    List<Map<String, Object>> all() {
        return jdbc.queryForList("SELECT * FROM tournaments");
    }

    List<Map<String, Object>> search(String keyword) {
        return jdbc.queryForList("SELECT * FROM tournaments WHERE name LIKE ?", "%" + keyword + "%");
    }

    List<Map<String, Object>> byUser(String id) {
        return jdbc.queryForList("""
            SELECT t.*, u.username AS user_name
            FROM tournaments t JOIN users u ON t.id_users = u.id WHERE t.id_users = ?
            """, id);
    }

    Optional<Map<String, Object>> byId(String id) {
        return jdbc.queryForList("SELECT * FROM tournaments WHERE id = ?", id).stream().findFirst();
    }

    Map<String, Object> create(Map<String, Object> body) {
        return insert("tournaments", TOURNAMENT_FIELDS, body);
    }

    boolean hasUpdateFields(Map<String, Object> body) {
        return TOURNAMENT_FIELDS.stream().anyMatch(field -> hasValue(body.get(field)));
    }

    Map<String, Object> update(String id, Map<String, Object> body) {
        return update("tournaments", id, TOURNAMENT_FIELDS, body, field -> hasValue(body.get(field)));
    }

    boolean approve(String id, String approval) {
        int updated = jdbc.update("UPDATE tournaments SET approval_status = ? WHERE id = ?", approval, id);
        return updated > 0 || byId(id).isPresent();
    }

    void delete(String id) {
        jdbc.update("DELETE FROM tournaments WHERE id = ?", id);
    }

    List<Map<String, Object>> results() {
        return jdbc.queryForList(JOINED_RESULTS);
    }

    List<Map<String, Object>> searchResults(String keyword) {
        return jdbc.queryForList("SELECT * FROM tournament_results WHERE result_info LIKE ?", "%" + keyword + "%");
    }

    List<Map<String, Object>> resultsByUser(String userId) {
        return jdbc.queryForList(JOINED_RESULTS + "WHERE t.id_users = ?", userId);
    }

    Optional<Map<String, Object>> resultByTournament(String id) {
        return jdbc.queryForList("SELECT * FROM tournament_results WHERE tournament_id = ?", id).stream().findFirst();
    }

    Map<String, Object> createResult(Map<String, Object> body) {
        return insert("tournament_results", RESULT_FIELDS, body);
    }

    boolean hasResultUpdateFields(Map<String, Object> body) {
        return RESULT_FIELDS.stream().anyMatch(body::containsKey);
    }

    Map<String, Object> updateResult(String id, Map<String, Object> body) {
        return update("tournament_results", id, RESULT_FIELDS, body, body::containsKey);
    }

    void deleteResult(String id) {
        jdbc.update("DELETE FROM tournament_results WHERE id = ?", id);
    }

    private Map<String, Object> insert(String table, List<String> fields, Map<String, Object> body) {
        var placeholders = Collections.nCopies(fields.size(), "?");
        String sql = "INSERT INTO " + table + " (" + String.join(", ", fields) + ") VALUES ("
            + String.join(", ", placeholders) + ")";
        var key = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < fields.size(); i++) {
                statement.setObject(i + 1, body.get(fields.get(i)));
            }
            return statement;
        }, key);
        return response(key.getKey(), fields, body);
    }

    private Map<String, Object> update(String table, String id, List<String> fields, Map<String, Object> body,
                                       Predicate<String> isUpdate) {
        List<String> selected = fields.stream().filter(isUpdate).toList();
        List<String> assignments = selected.stream().map(field -> field + " = ?").toList();
        var values = new ArrayList<>(selected.stream().map(body::get).toList());
        values.add(id);
        jdbc.update("UPDATE " + table + " SET " + String.join(", ", assignments) + " WHERE id = ?", values.toArray());
        return response(id, fields, body);
    }

    private Map<String, Object> response(Object id, List<String> fields, Map<String, Object> body) {
        var result = new LinkedHashMap<String, Object>();
        result.put("id", id);
        fields.stream().filter(body::containsKey).forEach(field -> result.put(field, body.get(field)));
        return result;
    }

    private boolean hasValue(Object value) {
        if (value instanceof String text) {
            return !text.isEmpty();
        }
        if (value instanceof Number number) {
            return number.doubleValue() != 0;
        }
        return value != null && !Boolean.FALSE.equals(value);
    }
}
