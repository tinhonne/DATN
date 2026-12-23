package com.goalguard.backend.repository.chat;

import com.goalguard.backend.dto.response.chat.ChatResponses.ChatTurn;
import com.goalguard.backend.dto.response.chat.ChatCourtCard;
import com.goalguard.backend.service.chat.ChatHistoryService;
import com.goalguard.backend.integration.ai.AiClient;
import com.goalguard.backend.chat.ChatTools;
import com.goalguard.backend.config.ChatProperties;
import com.goalguard.backend.dto.response.chat.UserInsight;
import com.goalguard.backend.service.chat.ChatService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
@EnabledIfEnvironmentVariable(named="GOALGUARD_INTEGRATION_DB_URL",matches=".+")
class ChatToolsMySqlIntegrationTest {
    @Autowired ChatToolRepository tools;
    @Autowired ChatHistoryService history;
    @Autowired AiClient ai;
    @Autowired JdbcTemplate jdbc;
    @Autowired ChatService service;
    @Autowired ChatProperties properties;
    @DynamicPropertySource
    static void config(DynamicPropertyRegistry props) {
        props.add("spring.datasource.url",()->System.getenv("GOALGUARD_INTEGRATION_DB_URL"));
        props.add("GOALGUARD_JWT_SECRET",()->"goalguard-local-test-secret");
        // Construct the real Spring AI Gemini model, but never call the external service.
        props.add("spring.ai.model.chat",()->"google-genai");
        props.add("spring.ai.google.genai.api-key",()->"test-key-not-used-for-network");
    }

    @Test
    void searchFiltersAvailabilityWithSameConflictRules() {
        assertThat(ai.isConfigured()).isTrue();
        long user=user();
        String marker=UUID.randomUUID().toString();
        jdbc.update("INSERT INTO areas(name,status) VALUES (?,'active')",marker);
        long area=jdbc.queryForObject("SELECT id FROM areas WHERE name=?",Long.class,marker);
        jdbc.update("INSERT INTO field_types(type,status) VALUES (?,'active')",marker);
        long sport=jdbc.queryForObject("SELECT id FROM field_types WHERE type=?",Long.class,marker);
        long free=court(user,area,sport,marker+" free","active","approved");
        long busy=court(user,area,sport,marker+" busy","active","approved");
        court(user,area,sport,marker+" hidden","inactive","approved");
        court(user,area,sport,marker+" pending","active","pending");
        assertThat(tools.courtCategories()).filteredOn(category->category.sport().equals(marker))
            .singleElement().satisfies(category->assertThat(category.courtCount()).isEqualTo(2));
        assertThat(tools.courtAreas()).filteredOn(category->category.id()==area)
            .singleElement().satisfies(category->assertThat(category.courtCount()).isEqualTo(2));
        var date=LocalDate.of(2099,1,1); var start=LocalTime.of(18,0); var end=LocalTime.of(20,0);
        jdbc.update("INSERT INTO bookings(user_id,court_id,booking_date,start_time,end_time,payment_method,total_amount,status) VALUES (?,?,?,?,?,'cash',100000,'approved')",user,busy,date,start,end);
        jdbc.update("INSERT INTO bookings(user_id,court_id,booking_date,start_time,end_time,payment_method,total_amount,status) VALUES (?,?,?,?,?,'cash',100000,'cancelled_by_customer')",user,free,date,start,end);
        assertThat(tools.searchCourts(marker,marker,null,null,BigDecimal.valueOf(150000),date,start,end,5))
            .extracting(ChatCourtCard::id).containsExactly(free);
        assertThat(tools.searchCourts(marker,marker,null,null,null,date,end,LocalTime.of(21,0),5))
            .extracting(ChatCourtCard::id).containsExactlyInAnyOrder(free,busy);
        assertThat(tools.searchCourts(marker,marker,null,null,BigDecimal.valueOf(1),null,null,null,5)).isEmpty();
    }

    @Test
    void persistedHistoryIsIsolatedAndRestoresCards() {
        long owner=user(),other=user();
        String session=UUID.randomUUID().toString();
        var card=new ChatCourtCard(123,"Test court","Area","Sport",BigDecimal.valueOf(150000),null,BigDecimal.ZERO,0,null,null,null,false);
        history.append(owner,session,"question","answer",List.of(card));
        history.append(0,session,"guest question","guest answer",List.of());
        assertThat(history.conversationCount()).isGreaterThanOrEqualTo(2);
        assertThat(history.history(owner,session,20)).extracting(ChatTurn::role).containsExactly("user","model");
        assertThat(history.history(owner,session,20).get(1).courts()).containsExactly(card);
        assertThat(history.history(other,session,20)).isEmpty();
        assertThat(history.history(0,session,20).get(0).parts().get(0).text()).isEqualTo("guest question");
        history.clear(owner,session);
        assertThat(history.history(owner,session,20)).isEmpty();
        assertThat(history.history(0,session,20)).hasSize(2);
    }

    @Test
    void personalizedRankingUsesPastBookingsAndOwnRatingsWhileExplicitBudgetOverridesHistory() {
        long owner=user(), customer=user(),other=user();
        String marker=UUID.randomUUID().toString();
        jdbc.update("INSERT INTO areas(name,status) VALUES (?,'active'),(?,'active')",marker+" A",marker+" B");
        long preferredArea=jdbc.queryForObject("SELECT id FROM areas WHERE name=?",Long.class,marker+" A");
        long requestedArea=jdbc.queryForObject("SELECT id FROM areas WHERE name=?",Long.class,marker+" B");
        jdbc.update("INSERT INTO field_types(type,status) VALUES (?,'active'),(?,'active')",marker+" Badminton",marker+" Football");
        long preferredSport=jdbc.queryForObject("SELECT id FROM field_types WHERE type=?",Long.class,marker+" Badminton");
        long requestedSport=jdbc.queryForObject("SELECT id FROM field_types WHERE type=?",Long.class,marker+" Football");
        long favorite=court(owner,preferredArea,preferredSport,marker+" favorite","active","approved");
        long otherBadminton=court(owner,preferredArea,preferredSport,marker+" alternative","active","approved");
        long avoided=court(owner,preferredArea,preferredSport,marker+" avoided","active","approved");
        long football=court(owner,requestedArea,requestedSport,marker+" football","active","approved");
        long expensive=court(owner,requestedArea,requestedSport,marker+" expensive","active","approved");
        jdbc.update("UPDATE courts SET price=250000 WHERE id=?",football);
        jdbc.update("UPDATE courts SET price=250001 WHERE id=?",expensive);
        jdbc.update("UPDATE courts SET price=90000 WHERE id=?",avoided);
        LocalDate past=LocalDate.now(properties.zoneId()).minusDays(10);
        LocalDate future=LocalDate.now(properties.zoneId()).plusDays(10);
        jdbc.update("INSERT INTO bookings(user_id,court_id,booking_date,start_time,end_time,payment_method,total_amount,status) VALUES (?,?,?,?,?,'cash',300000,'final')",customer,favorite,past,LocalTime.of(19,0),LocalTime.of(21,0));
        jdbc.update("INSERT INTO bookings(user_id,court_id,booking_date,start_time,end_time,payment_method,total_amount,status) VALUES (?,?,?,?,?,'cash',500000,'approved')",customer,football,future,LocalTime.of(19,0),LocalTime.of(21,0));
        jdbc.update("INSERT INTO reviews(id_customer,id_courts,rating) VALUES (?,?,5),(?,?,1),(?,?,5)",customer,favorite,customer,avoided,other,football);

        var insight=service.insight(customer);
        assertThat(insight.bookingStats().totalBookings()).isEqualTo(1);
        assertThat(insight._technical().priceRange().average()).isEqualTo(150000L);
        assertThat(insight._technical().preferredFieldTypeIds()).containsExactly(preferredSport);
        assertThat(insight._technical().avoidedCourtIds()).containsExactly(avoided);
        assertThat(insight.preferredTimeSlot()).contains("Buổi tối");
        var session=UUID.randomUUID().toString();
        var chat=service.send(customer,session,"Gợi ý sân cho tôi",5);
        assertThat(chat.hasApiError()).isFalse();
        assertThat(chat.courts().get(0).id()).isEqualTo(favorite);
        assertThat(chat.courts().get(0).recommendationReasons()).contains("Bạn từng đánh giá cao sân này","Thuộc môn bạn thường chơi","Khu vực bạn thường đặt sân");
        assertThat(chat.courts().stream().map(ChatCourtCard::id)).contains(otherBadminton);
        assertThat(chat.reply()).contains("Buổi tối");
        assertThat(service.recommendations(customer,5).courts().get(0).id()).isEqualTo(favorite);
        var historicalCards=service.history(customer,session).get(1).courts();
        assertThat(historicalCards).containsExactlyElementsOf(chat.courts());
        assertThat(historicalCards.get(0).recommendationReasons()).isNotEmpty();
        assertThat(service.history(other,session)).isEmpty();
        var newCustomer=service.insight(other);
        assertThat(newCustomer.bookingStats().totalBookings()).isZero();
        assertThat(newCustomer.favoriteCourts()).extracting(UserInsight.RatedCourt::id).containsExactly(football);

        var advisor=new ChatTools(tools,properties,customer,insight);
        var advice=advisor.adviseCourts(marker+" Football",marker+" B",null,null,null,null,BigDecimal.valueOf(500000),120,6,
            null,null,null);
        assertThat(advice.items()).extracting(ChatCourtCard::id).containsExactly(football);
        assertThat(advice.items().get(0).estimatedCourtCost()).isEqualByComparingTo("500000");
        assertThat(advisor.getFallbackReply()).contains("6 người","ước tính");
        var booked=advisor.adviseCourts(marker+" Football",marker+" B",null,null,null,null,BigDecimal.valueOf(500000),120,6,
            future.toString(),"19:00","21:00");
        assertThat(booked.status()).isEqualTo("NO_RESULTS");
        assertThat(advisor.getCards()).isEmpty();
    }

    @Test
    void retrievesPolicyFromActualTable() {
        String marker=UUID.randomUUID().toString();
        jdbc.update("INSERT INTO residence_rules(title,content) VALUES (?,?)","Test regulation","x".repeat(4500)+marker);
        assertThat(tools.policies(marker,5,3500)).hasSize(1);
        assertThat((String)tools.policies(marker,5,3500).get(0).get("content")).contains(marker).hasSizeLessThanOrEqualTo(3500);
    }

    private long user() {
        String email=UUID.randomUUID()+"@example.test";
        jdbc.update("INSERT INTO users(email, username, password, role,status) VALUES (?,'Test player','fixture','isClient','active')",email);
        return jdbc.queryForObject("SELECT id FROM users WHERE email=?",Long.class,email);
    }
    private long court(long owner,long area,long sport,String name,String status,String approval) {
        jdbc.update("INSERT INTO courts(name,id_areas,id_field_types,id_users,status,approval_status,price) VALUES (?,?,?,?,?,?,150000)",name,area,sport,owner,status,approval);
        return jdbc.queryForObject("SELECT id FROM courts WHERE name=?",Long.class,name);
    }
}
