package com.goalguard.backend.integration.ai;

import com.goalguard.backend.chat.ChatTools;
import com.goalguard.backend.dto.response.chat.ChatResponses.ChatTurn;
import com.goalguard.backend.dto.response.chat.ChatResponses.AiUsage;
import java.util.List;

public interface AiClient {
    boolean isConfigured();
    String reply(String instructions, List<ChatTurn> messages, ChatTools tools);
    default AiUsage usage() { return null; }
}
