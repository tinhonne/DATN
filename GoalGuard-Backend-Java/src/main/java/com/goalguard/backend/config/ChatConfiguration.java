package com.goalguard.backend.config;

import com.google.genai.Client;
import com.google.genai.types.HttpOptions;
import com.google.genai.types.HttpRetryOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({ChatProperties.class, ChatAiProperties.class})
public class ChatConfiguration {
    @Bean
    @ConditionalOnProperty(name = "spring.ai.model.chat", havingValue = "google-genai")
    Client googleGenAiClient(ChatProperties properties, @Value("${spring.ai.google.genai.api-key}") String apiKey) {
        if (apiKey.isBlank()) {
            throw new IllegalStateException("Set GEMINI_API_KEY or disable GOALGUARD_AI_PROVIDER");
        }
        // Spring AI owns retries; avoid multiplying retries inside the Google SDK.
        return Client.builder().apiKey(apiKey).httpOptions(HttpOptions.builder().timeout(properties.timeoutMs())
            .retryOptions(HttpRetryOptions.builder().attempts(1).build()).build()).build();
    }
}
