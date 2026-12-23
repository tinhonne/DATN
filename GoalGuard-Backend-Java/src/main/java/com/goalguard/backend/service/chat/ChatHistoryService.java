package com.goalguard.backend.service.chat;

import com.goalguard.backend.dto.response.chat.ChatResponses.ChatTurn;
import com.goalguard.backend.dto.response.chat.ChatCourtCard;
import com.goalguard.backend.chat.ChatBookingDraft;
import java.util.List;

public interface ChatHistoryService {
    List<ChatTurn> history(long userId, String sessionId, int limit);
    void append(long userId, String sessionId, String message, String reply, List<ChatCourtCard> courts);
    void append(long userId, String sessionId, String message, String reply, List<ChatCourtCard> courts, ChatBookingDraft draft);
    void clear(long userId, String sessionId);
    int conversationCount();
}
