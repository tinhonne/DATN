package com.goalguard.backend.service.content;

import com.goalguard.backend.dto.request.content.CreateNewsRequest;
import com.goalguard.backend.dto.request.content.UpdateNewsRequest;
import com.goalguard.backend.dto.response.content.NewsResponse;
import java.util.List;
import java.util.Optional;

public interface NewsService {
    List<NewsResponse> list();

    List<NewsResponse> search(String query);

    Optional<NewsResponse> detail(String id);

    void create(CreateNewsRequest body);

    void update(String id, UpdateNewsRequest body);

    void delete(String id);
}
