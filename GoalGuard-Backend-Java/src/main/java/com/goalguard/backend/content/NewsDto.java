package com.goalguard.backend.content;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import java.sql.Timestamp;

final class NewsDto {
    private NewsDto() {}

    record Request(String name, String description, JsonNode image) {}

    record Response(Integer id, String name, String description, String image,
                    @JsonProperty("created_at") Timestamp createdAt,
                    @JsonProperty("updated_at") Timestamp updatedAt) {
        static Response from(NewsEntity news) {
            return new Response(news.id, news.name, news.description, news.image, news.createdAt, news.updatedAt);
        }
    }
}
