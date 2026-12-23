package com.goalguard.backend.service.chat;

import com.goalguard.backend.config.ChatProperties;
import com.goalguard.backend.chat.ChatBookingDraft;
import com.goalguard.backend.dto.response.chat.ChatResponses.ChatTurn;
import com.goalguard.backend.dto.response.chat.ChatResponses.Part;
import com.goalguard.backend.dto.response.chat.ChatCourtCard;
import com.goalguard.backend.entity.chat.ChatMessageEntity;
import com.goalguard.backend.repository.chat.ChatMessageRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class ChatHistoryServiceImpl implements ChatHistoryService {
    private final ChatMessageRepository repository;
    private final ChatProperties properties;
    private final ObjectMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<ChatTurn> history(long userId, String sessionId, int limit) {
        var rows = new ArrayList<>(repository.findByUserIdAndSessionIdOrderByIdDesc(owner(userId), sessionId,
            PageRequest.of(0, Math.min(limit, properties.historyLimit()))));
        Collections.reverse(rows);
        return rows.stream().map(row -> {
            var result=readResult(row.getCourtResults());
            return new ChatTurn(row.getRole(), List.of(new Part(row.getContent())),result.courts(),result.bookingDraft());
        }).toList();
    }

    @Override
    @Transactional
    public void append(long userId, String sessionId, String message, String reply, List<ChatCourtCard> courts) {
        append(userId,sessionId,message,reply,courts,null);
    }

    @Override
    @Transactional
    public void append(long userId, String sessionId, String message, String reply, List<ChatCourtCard> courts, ChatBookingDraft draft) {
        Integer owner = owner(userId);
        repository.saveAllAndFlush(List.of(
            new ChatMessageEntity(owner, sessionId, "user", message, null),
            new ChatMessageEntity(owner, sessionId, "model", reply, encode(courts,draft))));
        var recent = repository.findByUserIdAndSessionIdOrderByIdDesc(owner, sessionId,
            PageRequest.of(0, properties.historyLimit()));
        if (recent.size() == properties.historyLimit()) {
            repository.trimSession(owner, sessionId, recent.get(recent.size() - 1).getId());
        }
    }

    @Override
    @Transactional
    public void clear(long userId, String sessionId) {
        repository.clearSession(owner(userId), sessionId);
    }

    @Override
    @Transactional(readOnly = true)
    public int conversationCount() {
        return (int) Math.min(repository.countConversations(), Integer.MAX_VALUE);
    }

    @Scheduled(initialDelayString = "${goalguard.chat.cleanup-ms}", fixedDelayString = "${goalguard.chat.cleanup-ms}")
    @Transactional
    public void cleanup() {
        repository.deleteExpired(Instant.now().minus(properties.retentionDays(), ChronoUnit.DAYS));
    }

    private Integer owner(long id) { return id == 0 ? null : Math.toIntExact(id); }
    private String encode(List<ChatCourtCard> cards, ChatBookingDraft draft) {
        try { return mapper.writeValueAsString(draft == null ? cards : new StoredChatResult(cards,draft)); }
        catch (JsonProcessingException ex) { throw new IllegalStateException("Cannot serialize chat results", ex); }
    }
    private StoredChatResult readResult(String json) {
        if (json == null) return new StoredChatResult(List.of(),null);
        try {
            // Keep compatibility with messages stored before booking context was added.
            // Deserialize directly: a JSON tree may convert decimal values through floating point and change their precision/scale.
            return json.stripLeading().startsWith("[") ? new StoredChatResult(mapper.readValue(json,new TypeReference<List<ChatCourtCard>>() {}),null)
                : mapper.readValue(json,StoredChatResult.class);
        }
        catch (JsonProcessingException ex) { throw new IllegalStateException("Cannot read chat results", ex); }
    }

    private record StoredChatResult(List<ChatCourtCard> courts, ChatBookingDraft bookingDraft) {}
}
