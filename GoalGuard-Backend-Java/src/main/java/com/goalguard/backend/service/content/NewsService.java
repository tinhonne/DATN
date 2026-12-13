package com.goalguard.backend.service.content;

import com.goalguard.backend.dto.request.content.NewsRequest;
import com.goalguard.backend.dto.response.content.NewsResponse;
import java.util.List;
import java.util.Optional;

public interface NewsService {
    List<NewsResponse> list();

    List<NewsResponse> search(String query);

    Optional<NewsResponse> detail(String id);

    void create(NewsRequest body);

    void update(String id, NewsRequest body);

    void delete(String id);
}
