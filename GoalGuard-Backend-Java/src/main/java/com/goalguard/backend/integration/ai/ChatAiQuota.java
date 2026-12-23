package com.goalguard.backend.integration.ai;

import com.goalguard.backend.config.ChatAiProperties;
import com.goalguard.backend.dto.response.chat.ChatResponses.AiUsage;
import com.google.genai.errors.ApiException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.Deque;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientResponseException;

/** Application-wide counters and quota guard. All calls, including tool follow-ups, share this budget. */
@Component
@RequiredArgsConstructor
public class ChatAiQuota {
    private final ChatAiProperties properties;
    private final Deque<Instant> minute = new ArrayDeque<>();
    private LocalDate day;
    private long dailyRequests, requests, failures, quotaRejected, tokensIn, tokensOut;
    private Instant blockedUntil=Instant.EPOCH;

    public int maxCallsPerTurn() { return properties.maxCallsPerTurn(); }

    public ChatResponse call(ChatModel model, Prompt prompt) {
        reserve();
        try {
            ChatResponse response=model.call(prompt);
            if (response!=null && response.getMetadata()!=null && response.getMetadata().getUsage()!=null) {
                var usage=response.getMetadata().getUsage();
                synchronized (this) {
                    tokensIn+=usage.getPromptTokens()==null?0:usage.getPromptTokens();
                    tokensOut+=usage.getCompletionTokens()==null?0:usage.getCompletionTokens();
                }
            }
            return response;
        } catch (RuntimeException ex) {
            boolean limited=isRateLimited(ex);
            synchronized (this) {
                failures++;
                if (limited) blockedUntil=Instant.now().plusSeconds(properties.quotaCooldownSeconds());
            }
            if (limited) throw new ChatAiLimitException();
            throw ex;
        }
    }

    private synchronized void reserve() {
        Instant now=Instant.now();
        refresh(now);
        if (now.isBefore(blockedUntil)
            || (properties.maxRequestsPerMinute()>0 && minute.size()>=properties.maxRequestsPerMinute())
            || (properties.maxRequestsPerDay()>0 && dailyRequests>=properties.maxRequestsPerDay())) {
            quotaRejected++;
            throw new ChatAiLimitException();
        }
        minute.addLast(now);
        dailyRequests++;
        requests++;
    }

    public synchronized AiUsage usage() {
        Instant now=Instant.now(); refresh(now);
        return new AiUsage(requests,failures,quotaRejected,tokensIn,tokensOut,minute.size(),dailyRequests,
            properties.maxRequestsPerMinute(),properties.maxRequestsPerDay(),Math.max(0,blockedUntil.getEpochSecond()-now.getEpochSecond()));
    }

    private void refresh(Instant now) {
        LocalDate today=now.atZone(properties.zoneId()).toLocalDate();
        if (!today.equals(day)) { day=today; dailyRequests=0; }
        while (!minute.isEmpty() && !minute.peekFirst().isAfter(now.minusSeconds(60))) minute.removeFirst();
    }

    private boolean isRateLimited(Throwable ex) {
        for (int depth=0;ex!=null && depth<10;depth++,ex=ex.getCause()) {
            if (ex instanceof ApiException api && api.code()==429) return true;
            if (ex instanceof RestClientResponseException http && http.getStatusCode().value()==429) return true;
            if (ex.getCause()==ex) break;
        }
        return false;
    }
}
