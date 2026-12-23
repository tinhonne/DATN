package com.goalguard.backend.service.chat;

import com.goalguard.backend.chat.ChatPrompt;
import com.goalguard.backend.chat.ChatCatalogQuestions;
import com.goalguard.backend.chat.ChatState;
import com.goalguard.backend.chat.ChatTools;
import com.goalguard.backend.config.ChatProperties;
import com.goalguard.backend.config.ChatAiProperties;
import com.goalguard.backend.integration.ai.ChatAiQuota;
import com.goalguard.backend.integration.ai.ChatAiLimitException;
import com.goalguard.backend.projection.chat.CourtAdviceProjection;
import com.goalguard.backend.dto.response.chat.ChatCourtCard;
import com.goalguard.backend.dto.response.chat.ChatCourtCatalog.SportCategory;
import com.goalguard.backend.dto.response.chat.ChatCourtCatalog.AreaCategory;
import com.goalguard.backend.dto.response.chat.ChatResponses.ChatTurn;
import com.goalguard.backend.dto.response.chat.UserInsight;
import com.goalguard.backend.integration.ai.SpringAiClient;
import com.goalguard.backend.integration.ai.AiClient;
import com.goalguard.backend.repository.chat.ChatRepository;
import com.goalguard.backend.repository.chat.ChatToolRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.beans.factory.ObjectProvider;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class SpringAiChatTest {
    static final ChatProperties PROPS = new ChatProperties(5,100,20,2,3,60,100,30,30000,4000,3500,"Asia/Ho_Chi_Minh");
    static final ChatCourtCard CARD = new ChatCourtCard(27,"Real court","Thanh Xuan","Badminton",
        BigDecimal.valueOf(150000),null,BigDecimal.valueOf(4.5),2,null,null,null,false);

    @SuppressWarnings("unchecked")
    private SpringAiClient client(ChatModel model) {
        ObjectProvider<ChatModel> models=mock(ObjectProvider.class);
        when(models.getIfAvailable()).thenReturn(model);
        ObjectProvider<ToolCallingManager> managers=mock(ObjectProvider.class);
        when(managers.getIfAvailable(any())).thenReturn(ToolCallingManager.builder().build());
        return new SpringAiClient(models,managers,PROPS,new ChatAiQuota(new ChatAiProperties(0,0,3,60,"America/Los_Angeles")));
    }

    private ChatResponse toolCall(String name,String args) {
        return new ChatResponse(List.of(new Generation(AssistantMessage.builder().content("")
            .toolCalls(List.of(new AssistantMessage.ToolCall("1","function",name,args))).build())));
    }

    @Test
    void modelRequestsRealToolAndReceivesQueryResult() {
        var repository=mock(ChatToolRepository.class);
        when(repository.searchCourts(eq("Badminton"),isNull(),isNull(),isNull(),isNull(),isNull(),isNull(),isNull(),eq(5)))
            .thenReturn(List.of(CARD));
        var tools=new ChatTools(repository,PROPS,0,UserInsight.empty());
        ChatModel model=mock(ChatModel.class);
        when(model.call(any(Prompt.class))).thenReturn(toolCall("searchCourts","{\"sport\":\"Badminton\"}"))
            .thenAnswer(invocation->{
                Prompt prompt=invocation.getArgument(0);
                assertThat(prompt.getInstructions()).anyMatch(m->m instanceof ToolResponseMessage && m.toString().contains("Real court"));
                return new ChatResponse(List.of(new Generation(new AssistantMessage("Found a court"))));
            });
        assertThat(client(model).reply("Only use tools",List.of(new ChatTurn("user","Find courts")),tools)).isEqualTo("Found a court");
        assertThat(tools.getCards()).containsExactly(CARD);
        verify(repository).searchCourts(eq("Badminton"),isNull(),isNull(),isNull(),isNull(),isNull(),isNull(),isNull(),eq(5));
    }

    @Test
    void modelCannotAccessUnregisteredToolOrLoopUnbounded() {
        ChatModel model=mock(ChatModel.class);
        var repo=mock(ChatToolRepository.class);
        var tools=new ChatTools(repo,PROPS,0,UserInsight.empty());
        when(model.call(any(Prompt.class))).thenReturn(toolCall("executeSql","{}"));
        assertThatThrownBy(()->client(model).reply("rules",List.of(new ChatTurn("user","hello")),tools))
            .isInstanceOf(IllegalStateException.class).hasMessageContaining("Invalid AI tool");
        verifyNoInteractions(repo);
        when(model.call(any(Prompt.class))).thenReturn(toolCall("myBookings","{}"));
        assertThatThrownBy(()->client(model).reply("rules",List.of(new ChatTurn("user","hello")),tools))
            .isInstanceOf(IllegalStateException.class).hasMessageContaining("round limit");
        verifyNoInteractions(repo);
    }

    @Test
    void validatesScheduleAndScopesCustomerToolsToAuthenticatedAccount() {
        var repo=mock(ChatToolRepository.class);
        var guest=new ChatTools(repo,PROPS,0,UserInsight.empty());
        assertThat(guest.myBookings().status()).isEqualTo("LOGIN_REQUIRED");
        assertThat(guest.myOrders().status()).isEqualTo("LOGIN_REQUIRED");
        assertThat(guest.searchCourts(null,null,null,null,null,"2099-01-01",null,null).status()).isEqualTo("NEED_TIME");
        assertThat(guest.searchCourts(null,null,null,null,null,"2099-01-01","20:00","18:00").status()).isEqualTo("INVALID_TIME");
        assertThat(guest.searchCourts(null,null,null,null,null,"2000-01-01","18:00","20:00").status()).isEqualTo("INVALID_TIME");
        verifyNoInteractions(repo);
        var authenticated=new ChatTools(repo,PROPS,7,UserInsight.empty());
        when(repo.bookings(7,5)).thenReturn(List.of());
        when(repo.orders(7,5)).thenReturn(List.of());
        authenticated.myBookings(); authenticated.myOrders();
        verify(repo).bookings(7,5);
        verify(repo).orders(7,5);
    }

    @Test
    void userRequestOverridesHistoryAndLiveResultsArePersisted() {
        var repo=mock(ChatRepository.class);
        var toolRepo=mock(ChatToolRepository.class);
        var histories=mock(ChatHistoryService.class);
        var ai=mock(AiClient.class);
        when(histories.history(0,"session",20)).thenReturn(List.of(new ChatTurn("user","earlier"),new ChatTurn("model","reply")));
        var card=new ChatCourtCard(27,"Real court","Thanh Xuan","Badminton",BigDecimal.valueOf(150000),null,
            BigDecimal.valueOf(4.5),2,LocalDate.parse("2099-01-01"),LocalTime.parse("18:00"),LocalTime.parse("20:00"),true);
        when(toolRepo.searchCourts(eq("Badminton"),eq("Thanh Xuan"),isNull(),isNull(),isNull(),eq(card.bookingDate()),
            eq(card.startTime()),eq(card.endTime()),eq(5))).thenReturn(List.of(card));
        when(ai.reply(anyString(),anyList(),any())).thenAnswer(invocation->{
            ChatTools tools=invocation.getArgument(2);
            tools.searchCourts("Badminton","Thanh Xuan",null,null,null,"2099-01-01","18:00","20:00");
            return "Found live results";
        });
        var service=new ChatServiceImpl(repo,new ChatState(PROPS),new ChatPrompt(PROPS),ai,PROPS,toolRepo,histories);
        var result=service.send(0,"session","Find badminton tomorrow",2);
        assertThat(result.courts()).containsExactly(card);
        assertThat(result.rateLimitMax()).isEqualTo(3);
        verify(histories).append(0,"session","Find badminton tomorrow","Found live results",List.of(card));
    }

    @Test
    void complexBudgetAdviceCallsModelOnlyOnceAndUsesStrictTotalBudget() {
        var repo=mock(ChatToolRepository.class);
        when(repo.adviseCourts(argThat(c->c.totalBudget().compareTo(BigDecimal.valueOf(400000))==0
                && c.maxHourlyPrice().compareTo(BigDecimal.valueOf(200000))==0 && c.durationMinutes()==120
                && c.players()==6 && "Badminton".equals(c.sport())),any(UserInsight.class),eq(5)))
            .thenReturn(List.of(new CourtAdviceProjection(CARD,2,1,"Public address")));
        var model=mock(ChatModel.class);
        when(model.call(any(Prompt.class))).thenReturn(toolCall("adviseCourts","{\"sport\":\"Badminton\",\"totalBudget\":400000,\"durationMinutes\":120,\"players\":6}"));
        var client=client(model);
        var tools=new ChatTools(repo,PROPS,0,UserInsight.empty());
        String response=client.reply("rules",List.of(new ChatTurn("user","400k for 6 people in 2 hours")),tools);
        assertThat(response).contains("Real court","6 người","chưa gồm phụ phí");
        assertThat(tools.getCards().get(0).estimatedCourtCost()).isEqualByComparingTo("300000");
        assertThat(tools.getCards().get(0).recommendationReasons()).anyMatch(r->r.contains("ngân sách"));
        assertThat(client.usage().providerCalls()).isEqualTo(1);
        verify(model,times(1)).call(any(Prompt.class));
    }

    @Test
    void adviceDoesNotInventDurationOrSilentlyRelaxBudget() {
        var repo=mock(ChatToolRepository.class);
        var tools=new ChatTools(repo,PROPS,0,UserInsight.empty());
        assertThat(tools.adviseCourts(null,null,null,null,null,null,BigDecimal.valueOf(500000),null,6,null,null,null).status()).isEqualTo("NEED_DURATION");
        verifyNoInteractions(repo);
        assertThat(tools.adviseCourts("Badminton",null,null,null,null,BigDecimal.valueOf(100000),BigDecimal.valueOf(500000),120,6,
            null,null,null).status()).isEqualTo("NO_RESULTS");
        verify(repo,times(1)).adviseCourts(argThat(c->c.maxHourlyPrice().compareTo(BigDecimal.valueOf(100000))==0),any(UserInsight.class),eq(5));
        assertThat(tools.getFallbackReply()).contains("chưa tự thay đổi điều kiện");
    }

    @Test
    void aiQuotaCountsProviderCallsAndRejectsBeforeCallingGemini() {
        var model=mock(ChatModel.class);
        var quota=new ChatAiQuota(new ChatAiProperties(1,2,3,60,"America/Los_Angeles"));
        var prompt=new Prompt("test");
        quota.call(model,prompt);
        assertThatThrownBy(()->quota.call(model,prompt)).isInstanceOf(ChatAiLimitException.class);
        verify(model,times(1)).call(prompt);
        assertThat(quota.usage().providerCalls()).isEqualTo(1);
        assertThat(quota.usage().rejectedCalls()).isEqualTo(1);
    }

    @Test
    void quota429OpensCooldownAndPreventsRepeatedProviderCalls() {
        var model=mock(ChatModel.class);
        var quota=new ChatAiQuota(new ChatAiProperties(0,0,3,60,"America/Los_Angeles"));
        var prompt=new Prompt("test");
        when(model.call(prompt)).thenThrow(new RuntimeException(new com.google.genai.errors.ClientException(429,"quota","RESOURCE_EXHAUSTED")));
        assertThatThrownBy(()->quota.call(model,prompt)).isInstanceOf(ChatAiLimitException.class);
        assertThatThrownBy(()->quota.call(model,prompt)).isInstanceOf(ChatAiLimitException.class);
        verify(model,times(1)).call(prompt);
        assertThat(quota.usage().failedCalls()).isEqualTo(1);
        assertThat(quota.usage().cooldownSecondsRemaining()).isPositive();
    }

    @Test
    void emptyModelResponseRetriesOnce() {
        var model = mock(ChatModel.class);
        var tools = new ChatTools(mock(ChatToolRepository.class),PROPS,0,UserInsight.empty());
        var empty = new ChatResponse(List.of());
        when(model.call(any(Prompt.class))).thenReturn(empty, new ChatResponse(List.of(new Generation(new AssistantMessage("Recovered")))));
        assertThat(client(model).reply("rules",List.of(new ChatTurn("user","hello")),tools)).isEqualTo("Recovered");
        verify(model,times(2)).call(any(Prompt.class));
        reset(model);
        when(model.call(any(Prompt.class))).thenReturn(empty);
        assertThatThrownBy(()->client(model).reply("rules",List.of(new ChatTurn("user","hello")),tools))
            .isInstanceOf(IllegalStateException.class).hasMessageContaining("empty");
        verify(model,times(2)).call(any(Prompt.class));
    }

    @Test
    void missingEndTimeReturnsBusinessClarificationWithoutSecondModelCall() {
        var repo=mock(ChatToolRepository.class);
        var model=mock(ChatModel.class);
        when(model.call(any(Prompt.class))).thenReturn(toolCall("searchCourts","{\"courtId\":27,\"date\":\"2099-01-01\",\"startTime\":\"20:00\"}"))
            .thenReturn(new ChatResponse(List.of()));
        var tools=new ChatTools(repo,PROPS,0,UserInsight.empty());
        assertThat(client(model).reply("rules",List.of(new ChatTurn("user","ngày mai 20h")),tools)).contains("giờ kết thúc", "thời lượng");
        verify(model,times(1)).call(any(Prompt.class));
        verifyNoInteractions(repo);
    }

    @Test
    void emptyGeminiResponseAfterToolReturnsActualSearchResults() {
        var repo=mock(ChatToolRepository.class);
        when(repo.searchCourts(eq("Badminton"),isNull(),isNull(),isNull(),isNull(),isNull(),isNull(),isNull(),eq(5))).thenReturn(List.of(CARD));
        var model=mock(ChatModel.class);
        when(model.call(any(Prompt.class))).thenReturn(toolCall("searchCourts","{\"sport\":\"Badminton\"}"))
            .thenReturn(new ChatResponse(List.of()));
        var tools=new ChatTools(repo,PROPS,0,UserInsight.empty());
        assertThat(client(model).reply("rules",List.of(new ChatTurn("user","Find courts")),tools)).contains("1 sân", "chưa kiểm tra lịch trống");
        assertThat(tools.getCards()).containsExactly(CARD);
        verify(model,times(2)).call(any(Prompt.class));
    }

    @Test
    void bookingToolPersistsSelectedCourtAndPartialScheduleWithoutModelFollowup() {
        var repo=mock(ChatToolRepository.class);
        when(repo.searchCourts(null,null,null,27L,null,null,null,null,5)).thenReturn(List.of(CARD));
        var model=mock(ChatModel.class);
        when(model.call(any(Prompt.class))).thenReturn(toolCall("prepareCourtBooking","{\"courtId\":27,\"date\":\"2099-01-01\",\"startTime\":\"20:00\"}"));
        var tools=new ChatTools(repo,PROPS,0,UserInsight.empty());
        assertThat(client(model).reply("rules",List.of(new ChatTurn("user","book it")),tools)).contains("Real court", "20:00", "bao lâu");
        assertThat(tools.getBookingDraft().courtId()).isEqualTo(27);
        assertThat(tools.getBookingDraft().date()).isEqualTo(LocalDate.of(2099,1,1));
        assertThat(tools.getBookingDraft().endTime()).isNull();
        verify(model,times(1)).call(any(Prompt.class));
    }

    @Test
    void generalCatalogUsesFullDatabaseCategoriesEvenAfterEarlierConversation() {
        var repo=mock(ChatRepository.class);
        var toolRepo=mock(ChatToolRepository.class);
        var histories=mock(ChatHistoryService.class);
        var ai=mock(AiClient.class);
        String question="bạn có những sân nào và có các môn thẻ thao nào?";
        when(histories.history(0,"session",20)).thenReturn(List.of(new ChatTurn("user","xin chào"),new ChatTurn("model","Chào bạn"),
            new ChatTurn("user","tôi muốn đặt sân"),new ChatTurn("model","Bạn muốn chơi môn nào?")));
        when(toolRepo.courtCategories()).thenReturn(List.of(new SportCategory("Cầu lông",8),new SportCategory("Bóng đá",2)));
        when(toolRepo.courtAreas()).thenReturn(List.of(new AreaCategory(1,"Hà Đông",8),new AreaCategory(2,"Thanh Xuân",2)));
        when(toolRepo.searchCourts(null,null,null,null,null,null,null,null,5)).thenReturn(List.of(CARD));
        var service=new ChatServiceImpl(repo,new ChatState(PROPS),new ChatPrompt(PROPS),ai,PROPS,toolRepo,histories);
        var result=service.send(0,"session",question,2);
        assertThat(result.reply()).contains("10 sân", "Cầu lông", "Bóng đá", "2 khu vực", "Hà Đông", "Thanh Xuân");
        assertThat(result.hasApiError()).isFalse();
        assertThat(result.courts()).containsExactly(CARD);
        verify(histories).append(0,"session",question,result.reply(),List.of(CARD));
        verifyNoInteractions(ai);
        assertThat(ChatCatalogQuestions.matches("Có những môn thể thao nào?")).isTrue();
        assertThat(ChatCatalogQuestions.matches("bạn có mấy môn thể thao và có bao nhiêu khu vực")).isTrue();
        assertThat(ChatCatalogQuestions.matches("bạn có những sân nào ở Thanh Xuân?" )).isFalse();
        assertThat(ChatCatalogQuestions.matches("có sân nào trống tối mai không?")).isFalse();
        assertThat(ChatCatalogQuestions.matches("có sân cầu lông nào dưới 200k?")).isFalse();
    }

    @Test
    void modelCanBrowseCatalogAndReceiveSportsNotInExampleCards() {
        var repo=mock(ChatToolRepository.class);
        when(repo.courtCategories()).thenReturn(List.of(new SportCategory("Badminton",8),new SportCategory("Football",2)));
        when(repo.searchCourts(null,null,null,null,null,null,null,null,5)).thenReturn(List.of(CARD));
        var model=mock(ChatModel.class);
        when(model.call(any(Prompt.class))).thenReturn(toolCall("browseCourts","{}"))
            .thenAnswer(invocation->{
                Prompt prompt=invocation.getArgument(0);
                assertThat(prompt.getInstructions()).anyMatch(m->m instanceof ToolResponseMessage && m.toString().contains("Football"));
                return new ChatResponse(List.of(new Generation(new AssistantMessage("Badminton and Football"))));
            });
        var tools=new ChatTools(repo,PROPS,0,UserInsight.empty());
        assertThat(client(model).reply("rules",List.of(new ChatTurn("user","Sports?")),tools)).contains("Football");
        assertThat(tools.getCards()).containsExactly(CARD);
    }

    @Test
    void configuredRateLimitEnforced() {
        var s=new ChatState(PROPS);
        assertThat(s.checkRate("user:1").remaining()).isEqualTo(2);
        s.checkRate("user:1"); s.checkRate("user:1");
        assertThat(s.checkRate("user:1").retryAfter()).isPositive();
        assertThat(s.checkRate("user:2").remaining()).isEqualTo(2);
    }
}
