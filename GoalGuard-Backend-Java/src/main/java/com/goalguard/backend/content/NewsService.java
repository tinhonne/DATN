package com.goalguard.backend.content;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class NewsService {
    private final NewsRepository news;

    NewsService(NewsRepository news) {
        this.news = news;
    }

    List<NewsDto.Response> list() {
        return news.findAll().stream().map(NewsDto.Response::from).toList();
    }

    List<NewsDto.Response> search(String query) {
        return news.search("%" + query + "%").stream().map(NewsDto.Response::from).toList();
    }

    Optional<NewsDto.Response> detail(String id) {
        return news.findByLegacyId(id).map(NewsDto.Response::from);
    }

    void create(NewsDto.Request body) {
        var entity = new NewsEntity();
        entity.name = body.name();
        entity.description = body.description();
        entity.image = ContentRequestValues.text(body.image());
        news.save(entity);
    }

    @Transactional
    void update(String id, NewsDto.Request body) {
        news.findByLegacyId(id).ifPresent(entity -> {
            entity.name = body.name();
            entity.description = body.description();
            if (body.image() != null && body.image().isTextual() && !body.image().textValue().isEmpty()) {
                entity.image = body.image().textValue();
            }
        });
    }

    @Transactional
    void delete(String id) {
        news.deleteByLegacyId(id);
    }
}
