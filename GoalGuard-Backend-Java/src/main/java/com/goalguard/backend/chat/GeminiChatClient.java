package com.goalguard.backend.chat;

import com.fasterxml.jackson.databind.JsonNode;
import com.goalguard.backend.dto.response.chat.ChatResponses.ChatTurn;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class GeminiChatClient {
    private static final int MAX_REPLY_LENGTH = 4_000;
    private final RestClient http;
    private final String apiKey;
    private final String model;

    GeminiChatClient(RestClient.Builder builder, @Value("${GEMINI_API_KEY:}") String apiKey,
                     @Value("${GEMINI_MODEL:gemini-2.5-flash-lite}") String model) {
        this.apiKey = apiKey.trim();
        this.model = model.replaceFirst("^models/", "");
        if (!this.model.matches("[a-zA-Z0-9._-]+")) {
            throw new IllegalArgumentException("GEMINI_MODEL must be a model identifier");
        }
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(client);
        factory.setReadTimeout(Duration.ofSeconds(20));
        http = builder.clone().baseUrl("https://generativelanguage.googleapis.com")
            .requestFactory(factory).build();
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty();
    }

    public String reply(String instructions, List<ChatTurn> messages) {
        JsonNode result = http.post()
            .uri("/v1beta/models/{model}:generateContent", model)
            .header("x-goog-api-key", apiKey)
            .contentType(MediaType.APPLICATION_JSON)
            .body(Map.of("systemInstruction", Map.of("parts", List.of(Map.of("text", instructions))),
                "contents", messages, "generationConfig", Map.of("maxOutputTokens", 2048)))
            .retrieve().body(JsonNode.class);
        if (result == null) {
            throw new IllegalStateException("Gemini response was empty");
        }

        StringBuilder reply = new StringBuilder();
        for (JsonNode part : result.path("candidates").path(0).path("content").path("parts")) {
            if (!part.path("thought").asBoolean()) {
                reply.append(part.path("text").asText(""));
            }
        }
        String text = reply.toString().strip();
        if (text.isEmpty()) {
            throw new IllegalStateException("Gemini response contained no text");
        }
        return text.length() > MAX_REPLY_LENGTH ? text.substring(0, MAX_REPLY_LENGTH) : text;
    }
}
