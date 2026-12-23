package com.goalguard.backend.controller.chat;

import java.util.List;
import java.util.UUID;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@EnabledIfEnvironmentVariable(named="GOALGUARD_INTEGRATION_DB_URL",matches=".+")
class ChatEndToEndMySqlIntegrationTest {
    @MockitoBean ChatModel model;
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @DynamicPropertySource
    static void config(DynamicPropertyRegistry props) {
        props.add("spring.datasource.url",()->System.getenv("GOALGUARD_INTEGRATION_DB_URL"));
        props.add("GOALGUARD_JWT_SECRET",()->"goalguard-local-test-secret");
        props.add("spring.ai.model.chat",()->"none");
    }

    @Test
    void customerBookingConversationRetainsCourtAndScheduleEvenWhenGeminiIsUnavailable() throws Exception {
        String marker=UUID.randomUUID().toString();
        String session=UUID.randomUUID().toString();
        String areaName="Hà Đông "+marker;
        String courtName="Sân cầu lông PTIT";
        jdbc.update("INSERT INTO users(email,username,password,role,status) VALUES (?, 'Court owner','fixture','isSeller','active')",marker+"@example.test");
        long owner=jdbc.queryForObject("SELECT id FROM users WHERE email=?",Long.class,marker+"@example.test");
        jdbc.update("INSERT INTO areas(name,status) VALUES (?,'active')",areaName);
        long area=jdbc.queryForObject("SELECT id FROM areas WHERE name=?",Long.class,areaName);
        jdbc.update("INSERT INTO field_types(type,status) VALUES (?,'active')","Cầu lông "+marker);
        long sport=jdbc.queryForObject("SELECT id FROM field_types WHERE type=?",Long.class,"Cầu lông "+marker);
        jdbc.update("INSERT INTO courts(name,id_areas,id_field_types,id_users,status,approval_status,price) VALUES (?, ?, ?, ?, 'active','approved',120000)",courtName,area,sport,owner);
        long court=jdbc.queryForObject("SELECT id FROM courts WHERE name=?",Long.class,courtName);
        when(model.call(any(Prompt.class))).thenThrow(new IllegalStateException("Provider unavailable"));
        LocalDate tomorrow=LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(1);

        chat(session,"Gợi ý sân cho tôi").andExpect(jsonPath("$.result.courts[0].id").value(court));
        chat(session,"bạn có mấy môn thể thao và có bao nhiêu khu vực")
            .andExpect(jsonPath("$.result.reply").value(org.hamcrest.Matchers.containsString(areaName)))
            .andExpect(jsonPath("$.result.reply").value(org.hamcrest.Matchers.containsString("khu vực")));
        chat(session,"tôi muốn đặt sân cầu lông Ptit")
            .andExpect(jsonPath("$.result.reply").value(org.hamcrest.Matchers.containsString(courtName)))
            .andExpect(jsonPath("$.result.courts[0].id").value(court));
        chat(session,"ngày mai 20h")
            .andExpect(jsonPath("$.result.reply").value(org.hamcrest.Matchers.containsString("bao lâu")))
            .andExpect(jsonPath("$.result.reply").value(org.hamcrest.Matchers.containsString("20:00")))
            .andExpect(jsonPath("$.result.courts[0].availabilityChecked").value(false));
        chat(session,"2 tiếng");
        mvc.perform(get("/api/chatbot/history").param("sessionId",session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.result.messageCount").value(10))
            .andExpect(jsonPath("$.result.messages[9].courts[0].id").value(court))
            .andExpect(jsonPath("$.result.messages[9].courts[0].bookingDate").value(tomorrow.toString()))
            .andExpect(jsonPath("$.result.messages[9].courts[0].startTime").value("20:00:00"))
            .andExpect(jsonPath("$.result.messages[9].courts[0].endTime").value("22:00:00"))
            .andExpect(jsonPath("$.result.messages[9].courts[0].availabilityChecked").value(true))
            .andExpect(jsonPath("$.result.messages[9].bookingDraft").doesNotExist());

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM bookings WHERE court_id=?",Long.class,court)).isZero();
        jdbc.update("INSERT INTO bookings(user_id,court_id,booking_date,start_time,end_time,payment_method,total_amount,status) VALUES (?,?,?,?,?,'cash',240000,'approved')",owner,court,tomorrow,LocalTime.of(20,0),LocalTime.of(22,0));
        chat(session,"ngày mai từ 20h đến 22h")
            .andExpect(jsonPath("$.result.reply").value(org.hamcrest.Matchers.containsString("không còn trống")))
            .andExpect(jsonPath("$.result.courts").isEmpty());
        chat(session,"từ 18h đến 20h")
            .andExpect(jsonPath("$.result.courts[0].id").value(court))
            .andExpect(jsonPath("$.result.courts[0].availabilityChecked").value(true));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM bookings WHERE court_id=?",Long.class,court)).isEqualTo(1);
        verifyNoInteractions(model);
    }

    private ResultActions chat(String session,String message) throws Exception {
        return mvc.perform(post("/api/chatbot/send").with(request->{request.setRemoteAddr("127.0.0.2");return request;})
            .contentType(MediaType.APPLICATION_JSON).content("{\"sessionId\":\""+session+"\",\"message\":\""+message+"\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result.hasApiError").value(false));
    }

    @Test
    void multiTurnCatalogQuestionReturnsRealSportsWithoutAnotherModelCall() throws Exception {
        String marker=UUID.randomUUID().toString();
        String session=UUID.randomUUID().toString();
        jdbc.update("INSERT INTO users(email,username,password,role,status) VALUES (?, 'Court owner','fixture','isSeller','active')",marker+"@example.test");
        long owner=jdbc.queryForObject("SELECT id FROM users WHERE email=?",Long.class,marker+"@example.test");
        jdbc.update("INSERT INTO areas(name,status) VALUES (?,'active')",marker);
        long area=jdbc.queryForObject("SELECT id FROM areas WHERE name=?",Long.class,marker);
        for (String sportName : List.of("Badminton "+marker,"Football "+marker)) {
            jdbc.update("INSERT INTO field_types(type,status) VALUES (?,'active')",sportName);
            long sport=jdbc.queryForObject("SELECT id FROM field_types WHERE type=?",Long.class,sportName);
            jdbc.update("INSERT INTO courts(name,id_areas,id_field_types,id_users,status,approval_status,price) VALUES (?, ?, ?, ?, 'active','approved',150000)",sportName,area,sport,owner);
        }
        when(model.call(any(Prompt.class)))
            .thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage("Chào bạn!")))))
            .thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage("Bạn muốn chơi môn gì?")))))
            .thenThrow(new IllegalStateException("Provider unavailable"));
        for (String message : List.of("xin chào","tôi muốn đặt sân","bạn có những sân nào và có các môn thẻ thao nào?")) {
            var result=mvc.perform(post("/api/chatbot/send").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"sessionId\":\""+session+"\",\"message\":\""+message+"\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.result.hasApiError").value(false));
            if (message.contains("thẻ thao")) {
                result.andExpect(jsonPath("$.result.reply").value(org.hamcrest.Matchers.containsString("Badminton "+marker)))
                    .andExpect(jsonPath("$.result.reply").value(org.hamcrest.Matchers.containsString("Football "+marker)))
                    .andExpect(jsonPath("$.result.courts").isNotEmpty());
            }
        }
        verify(model,times(2)).call(any(Prompt.class));
        mvc.perform(get("/api/chatbot/history").param("sessionId",session))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result.messageCount").value(6));
    }

    @Test
    void httpSendRunsSpringAiToolAgainstMySqlAndHistoryRestoresCards() throws Exception {
        String marker=UUID.randomUUID().toString();
        String session=UUID.randomUUID().toString();
        jdbc.update("INSERT INTO users(email,username,password,role,status) VALUES (?, 'Court owner','fixture','isSeller','active')",marker+"@example.test");
        long owner=jdbc.queryForObject("SELECT id FROM users WHERE email=?",Long.class,marker+"@example.test");
        jdbc.update("INSERT INTO areas(name,status) VALUES (?,'active')",marker);
        long area=jdbc.queryForObject("SELECT id FROM areas WHERE name=?",Long.class,marker);
        jdbc.update("INSERT INTO field_types(type,status) VALUES (?,'active')",marker);
        long sport=jdbc.queryForObject("SELECT id FROM field_types WHERE type=?",Long.class,marker);
        jdbc.update("INSERT INTO courts(name,id_areas,id_field_types,id_users,status,approval_status,price) VALUES (?, ?, ?, ?, 'active','approved',150000)",marker,area,sport,owner);
        long id=jdbc.queryForObject("SELECT id FROM courts WHERE name=?",Long.class,marker);
        String args="{\"courtId\":"+id+",\"date\":\"2099-01-01\",\"startTime\":\"18:00\",\"endTime\":\"20:00\"}";
        var toolResponse=AssistantMessage.builder().content("").toolCalls(List.of(
            new AssistantMessage.ToolCall("call-1","function","searchCourts",args))).build();
        when(model.call(any(Prompt.class))).thenReturn(new ChatResponse(List.of(new Generation(toolResponse))))
            .thenAnswer(call->{
                Prompt prompt=call.getArgument(0);
                assertThat(prompt.getInstructions()).anyMatch(m->m instanceof ToolResponseMessage && m.toString().contains(marker));
                return new ChatResponse(List.of(new Generation(new AssistantMessage("There is an available court"))));
            });

        mvc.perform(post("/api/chatbot/send").contentType(MediaType.APPLICATION_JSON)
                .content("{\"sessionId\":\""+session+"\",\"message\":\"Find an available court\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("SUCCESS"))
            .andExpect(jsonPath("$.result.courts[0].id").value(id))
            .andExpect(jsonPath("$.result.courts[0].availabilityChecked").value(true))
            .andExpect(jsonPath("$.result.courts[0].bookingDate").value("2099-01-01"));
        mvc.perform(get("/api/chatbot/history").param("sessionId",session))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result.messageCount").value(2))
            .andExpect(jsonPath("$.result.messages[1].courts[0].id").value(id));
        mvc.perform(post("/api/chatbot/clear-history").contentType(MediaType.APPLICATION_JSON)
                .content("{\"sessionId\":\""+session+"\"}"))
            .andExpect(status().isOk());
        mvc.perform(get("/api/chatbot/history").param("sessionId",session))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result.messageCount").value(0));
    }
}
