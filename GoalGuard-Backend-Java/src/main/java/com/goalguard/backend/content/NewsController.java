package com.goalguard.backend.content;

import java.util.List;
import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/news")
class NewsController {
    private final NewsService news;

    NewsController(NewsService news) {
        this.news = news;
    }

    @GetMapping
    List<NewsDto.Response> list() {
        return news.list();
    }

    @GetMapping("/search")
    List<NewsDto.Response> search(@RequestParam(defaultValue = "undefined") String query) {
        return news.search(query);
    }

    @GetMapping("/{id}")
    ResponseEntity<?> detail(@PathVariable String id) {
        return news.detail(id).<ResponseEntity<?>>map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.status(404).body("News not found"));
    }

    @PostMapping
    Map<String, String> create(@RequestBody NewsDto.Request body) {
        news.create(body);
        return Map.of("message", "News created successfully");
    }

    @PutMapping("/{id}")
    Map<String, String> update(@PathVariable String id, @RequestBody NewsDto.Request body) {
        news.update(id, body);
        return Map.of("message", "News updated successfully");
    }

    @DeleteMapping("/{id}")
    Map<String, String> delete(@PathVariable String id) {
        news.delete(id);
        return Map.of("message", "News deleted successfully");
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<String> databaseError() {
        return ResponseEntity.internalServerError().body("Internal Server Error");
    }
}
