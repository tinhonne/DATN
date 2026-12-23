package com.goalguard.backend.controller.chat;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.goalguard.backend.auth.LegacyToken;
import com.goalguard.backend.exception.GlobalExceptionHandler;
import com.goalguard.backend.mapper.ValidationErrorMapper;
import com.goalguard.backend.dto.response.chat.ChatResponses.ChatReply;
import com.goalguard.backend.dto.response.chat.ChatResponses.ChatTurn;
import com.goalguard.backend.dto.response.chat.ChatResponses.CourtRecommendation;
import com.goalguard.backend.service.chat.ChatService;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class ChatControllerTest {
    private static final String SESSION = "e822c856a6a04a97acbbf194159fe012";
    private final ChatService chat = mock(ChatService.class);
    private final LegacyToken tokens = mock(LegacyToken.class);
    private MockMvc mvc;

    @BeforeEach
    void configureController() {
        when(chat.isEnabledAccount(9)).thenReturn(true);
        when(chat.isEnabledAccount(10)).thenReturn(true);
        mvc = MockMvcBuilders.standaloneSetup(new ChatController(chat, tokens))
            .setControllerAdvice(new GlobalExceptionHandler(new ValidationErrorMapper())).build();
    }

    @Test
    void userCannotRequestAnotherUsersInsight() throws Exception {
        when(tokens.parse("owner-token")).thenReturn(new LegacyToken.Claims(9, 0, 0));
        mvc.perform(get("/api/chatbot/user-insight").param("userId", "42")
                .header(HttpHeaders.AUTHORIZATION, "owner-token"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        verify(chat).isEnabledAccount(9);
        verifyNoMoreInteractions(chat);
    }

    @Test
    void disabledAccountCannotReadChatHistory() throws Exception {
        when(tokens.parse("disabled-token")).thenReturn(new LegacyToken.Claims(12, 0, 0));
        mvc.perform(get("/api/chatbot/history").param("sessionId", SESSION)
                .header(HttpHeaders.AUTHORIZATION, "disabled-token"))
            .andExpect(status().isForbidden());
        verify(chat).isEnabledAccount(12);
        verifyNoMoreInteractions(chat);
    }

    @Test
    void anotherLoginCannotReadTheOriginalSessionHistory() throws Exception {
        when(tokens.parse("owner-token")).thenReturn(new LegacyToken.Claims(9, 0, 0));
        when(tokens.parse("other-token")).thenReturn(new LegacyToken.Claims(10, 0, 0));
        when(chat.history(9, SESSION))
            .thenReturn(List.of(new ChatTurn("user", "Tin nhắn riêng")));
        when(chat.history(10, SESSION)).thenReturn(List.of());

        mvc.perform(get("/api/chatbot/history").param("sessionId", SESSION)
                .header(HttpHeaders.AUTHORIZATION, "owner-token"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.result.messages[0].parts[0].text").value("Tin nhắn riêng"));
        mvc.perform(get("/api/chatbot/history").param("sessionId", SESSION)
                .header(HttpHeaders.AUTHORIZATION, "other-token"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.result.messageCount").value(0));
    }

    @Test
    void guestCanSendWithoutSupplyingAnAccountId() throws Exception {
        when(chat.isConfigured()).thenReturn(true);
        when(chat.checkRate("guest:127.0.0.1")).thenReturn(new ChatService.RateResult(9, 0));
        when(chat.send(0, SESSION, "Chào bạn", 9))
            .thenReturn(new ChatReply("Chào bạn!", Instant.now(), null, 0, 9, false));

        mvc.perform(post("/api/chatbot/send").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"message":"Chào bạn","sessionId":"%s"}
                    """.formatted(SESSION)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value("SUCCESS"))
            .andExpect(jsonPath("$.result.reply").value("Chào bạn!"))
            .andExpect(jsonPath("$.result.rateLimitRemaining").value(9));
    }

    @Test
    void recommendationsPreserveLegacyJsonFields() throws Exception {
        when(tokens.parse("owner-token")).thenReturn(new LegacyToken.Claims(9, 0, 0));
        var court = new CourtRecommendation(11, "Sân A", "150000.00", null, "court.png",
            2, 3, "Hà Nội", "Tennis", "4.5000", 2);
        when(chat.recommendations(9, 5)).thenReturn(new ChatService.Recommendations(List.of(court), false));

        mvc.perform(get("/api/chatbot/recommended-courts").header(HttpHeaders.AUTHORIZATION, "owner-token"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.result[0].id_areas").value(2))
            .andExpect(jsonPath("$.result[0].id_field_types").value(3))
            .andExpect(jsonPath("$.result[0].area_name").value("Hà Nội"))
            .andExpect(jsonPath("$.result[0].field_type").value("Tennis"))
            .andExpect(jsonPath("$.result[0].price").value("150000.00"))
            .andExpect(jsonPath("$.result[0].avg_rating").value("4.5000"))
            .andExpect(jsonPath("$.result[0].review_count").value(2));
    }

    @Test
    void anonymousUserCannotViewCacheStats() throws Exception {
        mvc.perform(get("/api/chatbot/cache-stats"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.result.requireLogin").value(true));
        verifyNoInteractions(chat);
    }
}
