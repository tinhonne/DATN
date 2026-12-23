package com.goalguard.backend.integration.ai;

import com.goalguard.backend.chat.ChatTools;
import com.goalguard.backend.config.ChatProperties;
import com.goalguard.backend.dto.response.chat.ChatResponses.ChatTurn;
import com.goalguard.backend.dto.response.chat.ChatResponses.AiUsage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SpringAiClient implements AiClient {
    private final ObjectProvider<ChatModel> models;
    private final ObjectProvider<ToolCallingManager> managers;
    private final ChatProperties properties;
    private final ChatAiQuota quota;

    @Override
    public boolean isConfigured() { return models.getIfAvailable() != null; }

    @Override
    public AiUsage usage() { return quota.usage(); }

    @Override
    public String reply(String instructions, List<ChatTurn> history, ChatTools tools) {
        ChatModel model = models.getIfAvailable();
        if (model == null) throw new IllegalStateException("AI provider is disabled");

        var callbacks = ToolCallbacks.from(tools);
        var names = Arrays.stream(callbacks).map(callback -> callback.getToolDefinition().name()).collect(Collectors.toSet());
        var options = ToolCallingChatOptions.builder().toolCallbacks(callbacks).internalToolExecutionEnabled(false).build();
        List<Message> messages = new ArrayList<>();
        messages.add(new SystemMessage(instructions));
        for (ChatTurn turn : history) {
            String text = turn.parts().stream().map(part -> part.text()).collect(Collectors.joining("\n"));
            if ("model".equals(turn.role()) && turn.courts() != null && !turn.courts().isEmpty()) {
                text += "\nHistorical court references (not live availability): " + turn.courts().stream()
                    .map(card -> card.id() + ": " + card.name()).collect(Collectors.joining("; "));
            }
            if ("model".equals(turn.role()) && turn.bookingDraft() != null) {
                var draft=turn.bookingDraft();
                text += "\nBooking context (not a confirmed booking): court ID=" + draft.courtId() + ", date=" + draft.date()
                    + ", start=" + draft.startTime() + ", end=" + draft.endTime();
            }
            // Store/restore only user and assistant text, never system instructions or arbitrary tool calls.
            messages.add("user".equals(turn.role()) ? new UserMessage(text) : new AssistantMessage(text));
        }
        Prompt prompt = new Prompt(messages, options);
        ToolCallingManager manager = managers.getIfAvailable(ToolCallingManager.builder()::build);
        boolean retriedEmpty = false;
        int round = 0;
        int modelCalls=0;
        List<String> lastToolNames = List.of();
        while (true) {
            if (modelCalls>=quota.maxCallsPerTurn()) {
                if (tools.getFallbackReply()!=null) return tools.getFallbackReply();
                throw new ChatAiLimitException();
            }
            modelCalls++;
            ChatResponse response = quota.call(model,prompt);
            if (response == null || !response.hasToolCalls()) {
                String text = response == null || response.getResult() == null ? null : response.getResult().getOutput().getText();
                if (text != null && !text.isBlank()) {
                    text = text.strip();
                    return text.length() > properties.maxReplyChars() ? text.substring(0, properties.maxReplyChars()) : text;
                }
                String finishReason = response == null || response.getResult() == null ? "UNKNOWN" : response.getResult().getMetadata().getFinishReason();
                // Retry only an empty/malformed model turn once. Never retry safety-filtered or quota/transport errors here.
                log.warn("Empty chatbot model response, tool round {}, tools {}, finish reason {}", round, lastToolNames, finishReason);
                if (round > 0 && tools.getFallbackReply() != null) {
                    return tools.getFallbackReply();
                }
                if (!retriedEmpty && (finishReason == null || "UNKNOWN".equals(finishReason) || "STOP".equals(finishReason)
                    || "MALFORMED_FUNCTION_CALL".equals(finishReason))) {
                    retriedEmpty = true;
                    continue;
                }
                throw new IllegalStateException("AI response was empty");
            }
            if (round >= properties.maxToolRounds()) throw new IllegalStateException("Chat tool round limit exceeded");
            var calls = response.getResults().stream().flatMap(generation -> generation.getOutput().getToolCalls().stream()).toList();
            if (calls.isEmpty() || calls.size() > properties.searchLimit() || calls.stream().anyMatch(call -> !names.contains(call.name()))) {
                throw new IllegalStateException("Invalid AI tool calls");
            }
            lastToolNames=calls.stream().map(AssistantMessage.ToolCall::name).toList();
            tools.clearFeedback();
            var result = manager.executeToolCalls(prompt, response);
            // A missing booking input is a business decision, not a model generation task.
            if (calls.size() == 1 && tools.getClarificationReply() != null) {
                return tools.getClarificationReply();
            }
            if (calls.size() != 1) tools.clearFeedback();
            prompt = new Prompt(result.conversationHistory(), options);
            round++;
        }
    }
}
