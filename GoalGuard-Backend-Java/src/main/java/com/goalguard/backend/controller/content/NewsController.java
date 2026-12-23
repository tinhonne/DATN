package com.goalguard.backend.controller.content;

import com.goalguard.backend.base.response.BaseResponse;

import lombok.RequiredArgsConstructor;
import com.goalguard.backend.exception.AppException;
import com.goalguard.backend.exception.error.ContentError;
import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.dto.request.content.CreateNewsRequest;
import com.goalguard.backend.dto.request.content.UpdateNewsRequest;
import com.goalguard.backend.dto.response.content.ContentMessageResponse;
import com.goalguard.backend.dto.response.content.NewsResponse;
import com.goalguard.backend.service.content.NewsService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class NewsController {
    private final NewsService news;

    @GetMapping(ApiRoutes.NEWS_LIST)
    BaseResponse<List<NewsResponse>> list() {
        return BaseResponse.success(news.list());
    }

    @GetMapping(ApiRoutes.NEWS_SEARCH)
    BaseResponse<List<NewsResponse>> search(@RequestParam(defaultValue = "undefined") String query) {
        return BaseResponse.success(news.search(query));
    }

    @GetMapping(ApiRoutes.NEWS_DETAIL)
    BaseResponse<NewsResponse> detail(@PathVariable String id) {
        return news.detail(id).map(BaseResponse::success)
            .orElseThrow(() -> new AppException(ContentError.NEWS_NOT_FOUND));
    }

    @PostMapping(ApiRoutes.NEWS_CREATE)
    BaseResponse<ContentMessageResponse> create(@Valid @RequestBody CreateNewsRequest body) {
        news.create(body);
        return BaseResponse.success("News created successfully", new ContentMessageResponse("News created successfully"));
    }

    @PutMapping(ApiRoutes.NEWS_UPDATE)
    BaseResponse<ContentMessageResponse> update(@PathVariable String id, @Valid @RequestBody UpdateNewsRequest body) {
        news.update(id, body);
        return BaseResponse.success("News updated successfully", new ContentMessageResponse("News updated successfully"));
    }

    @DeleteMapping(ApiRoutes.NEWS_DELETE)
    BaseResponse<ContentMessageResponse> delete(@PathVariable String id) {
        news.delete(id);
        return BaseResponse.success("News deleted successfully", new ContentMessageResponse("News deleted successfully"));
    }
}
