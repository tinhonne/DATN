package com.goalguard.backend.controller.content;

import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.dto.request.content.CreateNewsRequest;
import com.goalguard.backend.dto.request.content.UpdateNewsRequest;
import com.goalguard.backend.dto.response.content.ContentMessageResponse;
import com.goalguard.backend.dto.response.content.NewsResponse;
import com.goalguard.backend.service.content.NewsService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class NewsController {
    private final NewsService news;

    public NewsController(NewsService news) {
        this.news = news;
    }

    @GetMapping(ApiRoutes.NEWS_LIST)
    List<NewsResponse> list() {
        return news.list();
    }

    @GetMapping(ApiRoutes.NEWS_SEARCH)
    List<NewsResponse> search(@RequestParam(defaultValue = "undefined") String query) {
        return news.search(query);
    }

    @GetMapping(ApiRoutes.NEWS_DETAIL)
    ResponseEntity<?> detail(@PathVariable String id) {
        return news.detail(id).<ResponseEntity<?>>map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.status(404).body("News not found"));
    }

    @PostMapping(ApiRoutes.NEWS_CREATE)
    ContentMessageResponse create(@Valid @RequestBody CreateNewsRequest body) {
        news.create(body);
        return new ContentMessageResponse("News created successfully");
    }

    @PutMapping(ApiRoutes.NEWS_UPDATE)
    ContentMessageResponse update(@PathVariable String id, @Valid @RequestBody UpdateNewsRequest body) {
        news.update(id, body);
        return new ContentMessageResponse("News updated successfully");
    }

    @DeleteMapping(ApiRoutes.NEWS_DELETE)
    ContentMessageResponse delete(@PathVariable String id) {
        news.delete(id);
        return new ContentMessageResponse("News deleted successfully");
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<String> databaseError() {
        return ResponseEntity.internalServerError().body("Internal Server Error");
    }
}
