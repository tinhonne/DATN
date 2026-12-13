package com.goalguard.backend.content;

import java.util.List;
import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/news")
class NewsController {
    private final JdbcTemplate jdbc;

    NewsController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping
    List<Map<String, Object>> list() {
        return jdbc.queryForList("SELECT * FROM news");
    }

    @GetMapping("/search")
    List<Map<String, Object>> search(@RequestParam(defaultValue = "undefined") String query) {
        String term = "%" + query + "%";
        return jdbc.queryForList("SELECT * FROM news WHERE name LIKE ? OR description LIKE ?", term, term);
    }

    @GetMapping("/{id}")
    ResponseEntity<?> detail(@PathVariable String id) {
        var rows = jdbc.queryForList("SELECT * FROM news WHERE id = ?", id);
        return rows.isEmpty()
            ? ResponseEntity.status(404).body("News not found")
            : ResponseEntity.ok(rows.get(0));
    }

    @PostMapping
    Map<String, String> create(@RequestBody Map<String, Object> body) {
        jdbc.update("INSERT INTO news (name, description, image) VALUES (?, ?, ?)",
            body.get("name"), body.get("description"), body.get("image"));
        return Map.of("message", "News created successfully");
    }

    @PutMapping("/{id}")
    Map<String, String> update(@PathVariable String id, @RequestBody Map<String, Object> body) {
        Object image = body.get("image");
        if (image instanceof String imagePath && !imagePath.isEmpty()) {
            jdbc.update("UPDATE news SET name = ?, description = ?, image = ? WHERE id = ?",
                body.get("name"), body.get("description"), imagePath, id);
        } else {
            jdbc.update("UPDATE news SET name = ?, description = ? WHERE id = ?",
                body.get("name"), body.get("description"), id);
        }
        return Map.of("message", "News updated successfully");
    }

    @DeleteMapping("/{id}")
    Map<String, String> delete(@PathVariable String id) {
        jdbc.update("DELETE FROM news WHERE id = ?", id);
        return Map.of("message", "News deleted successfully");
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<String> databaseError() {
        return ResponseEntity.internalServerError().body("Internal Server Error");
    }
}
