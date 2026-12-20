package com.goalguard.backend.service.impl.content;

import com.goalguard.backend.exception.AppException;
import com.goalguard.backend.exception.error.ContentError;
import com.goalguard.backend.dto.request.content.CreateNewsRequest;
import com.goalguard.backend.dto.request.content.UpdateNewsRequest;
import com.goalguard.backend.dto.response.content.NewsResponse;
import com.goalguard.backend.entity.content.NewsEntity;
import com.goalguard.backend.repository.content.NewsRepository;
import com.goalguard.backend.service.content.NewsService;
import com.goalguard.backend.util.content.ContentRequestValues;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NewsServiceImpl implements NewsService {
    private final NewsRepository news;

    public NewsServiceImpl(NewsRepository news) {
        this.news = news;
    }

    @Override
    public List<NewsResponse> list() {
        return news.findAll().stream().map(NewsServiceImpl::toResponse).toList();
    }

    @Override
    public List<NewsResponse> search(String query) {
        return news.search("%" + query + "%").stream().map(NewsServiceImpl::toResponse).toList();
    }

    @Override
    public Optional<NewsResponse> detail(String id) {
        return news.findByLegacyId(id).map(NewsServiceImpl::toResponse);
    }

    @Override
    public void create(CreateNewsRequest body) {
        var entity = new NewsEntity();
        entity.setName(body.name());
        entity.setDescription(body.description());
        entity.setImage(ContentRequestValues.text(body.image()));
        news.save(entity);
    }

    @Override
    @Transactional
    public void update(String id, UpdateNewsRequest body) {
        var entity = news.findByLegacyId(id)
            .orElseThrow(() -> new AppException(ContentError.NEWS_NOT_FOUND));
        entity.setName(body.name());
        entity.setDescription(body.description());
        if (body.image() != null && body.image().isTextual() && !body.image().textValue().isEmpty()) {
            entity.setImage(body.image().textValue());
        }
    }

    @Override
    @Transactional
    public void delete(String id) {
        news.deleteByLegacyId(id);
    }

    private static NewsResponse toResponse(NewsEntity news) {
        return new NewsResponse(news.getId(), news.getName(), news.getDescription(), news.getImage(),
            news.getCreatedAt(), news.getUpdatedAt());
    }
}
