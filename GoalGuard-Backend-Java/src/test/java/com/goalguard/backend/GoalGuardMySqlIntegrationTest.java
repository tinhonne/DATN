package com.goalguard.backend;

import com.goalguard.backend.auth.LegacyToken;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import com.goalguard.backend.config.ApiRoutes;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@EnabledIfEnvironmentVariable(named = "GOALGUARD_INTEGRATION_DB_URL", matches = ".+")
class GoalGuardMySqlIntegrationTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private LegacyToken tokens;

    @Autowired
    private RequestMappingHandlerMapping mappings;

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", () -> System.getenv("GOALGUARD_INTEGRATION_DB_URL"));
        properties.add("GOALGUARD_JWT_SECRET", () -> "goalguard-local-test-secret");
    }

    @Test
    void allApplicationEndpointsDeclareTheSharedResponse() {
        var externalCallbacks = java.util.Set.of(
            ApiRoutes.VN_PAY_BOOKING_IPN,
            ApiRoutes.VN_PAY_ORDER_IPN,
            ApiRoutes.VN_PAY_BOOKING_RETURN,
            ApiRoutes.VN_PAY_ORDER_RETURN);
        mappings.getHandlerMethods().forEach((mapping, handler) -> {
            for (String path : mapping.getPatternValues()) {
                if (path.startsWith("/api/") && !externalCallbacks.contains(path)) {
                    assertThat(handler.getMethod().getGenericReturnType().getTypeName())
                        .as(path).contains("com.goalguard.backend.base.response.BaseResponse");
                }
            }
        });
    }

    @Test
    void rejectsEmptyNotificationEmailsUsingNotEmpty() throws Exception {
        String admin = removalToken(insertCourtRemovalUser("isAdmin"));
        mvc.perform(post("/api/notifications/createNotificationByEmail")
                .header(HttpHeaders.AUTHORIZATION, admin).contentType("application/json")
                .content("""
                    {"title":"Test","content":"Example","emails":[]}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
            .andExpect(jsonPath("$.result.errors[?(@.field == 'emails')]").isNotEmpty());
    }

    @Test
    void distinguishesUnreviewedCourtFromMissingCourt() throws Exception {
        int court = insertCourtForRemoval();
        mvc.perform(get("/api/reviews/{id}", court))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.result").isEmpty());
        jdbc.update("UPDATE courts SET deleted_at = NOW() WHERE id = ?", court);
        mvc.perform(get("/api/reviews/{id}", court))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("COURT_NOT_FOUND"));
    }

    @Test
    void returnsCatalogWithLegacyTrailingSlash() throws Exception {
        String area = "Test area " + UUID.randomUUID();
        jdbc.update("INSERT INTO areas (name, status) VALUES (?, 'active')", area);
        mvc.perform(get("/api/areas/"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.result[0].name").value(area));
    }

    @Test
    void registersAndLogsInWithoutExposingPassword() throws Exception {
        String email = UUID.randomUUID() + "@example.test";
        mvc.perform(post("/api/auth/register").contentType("application/json")
                .content("""
                    {"username":"Test user","email":"%s","password":"test-password",
                     "role":"isClient","status":"active"}
                    """.formatted(email)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.result.status").value("noactive"))
            .andExpect(jsonPath("$.result.password").doesNotExist());
        mvc.perform(post("/api/auth/login").contentType("application/json")
                .content("""
                    {"email":"%s","password":"test-password"}
                    """.formatted(email)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.result.token").isString())
            .andExpect(jsonPath("$.result.user.role").value("isClient"))
            .andExpect(jsonPath("$.result.user.password").doesNotExist());
    }

    @Test
    void supportsRoleNotificationsOnTheImportedSchema() throws Exception {
        String admin = removalToken(insertCourtRemovalUser("isAdmin"));
        String client = removalToken(insertCourtRemovalUser("isClient"));
        String seller = removalToken(insertCourtRemovalUser("isSeller"));
        mvc.perform(post("/api/notifications").header(HttpHeaders.AUTHORIZATION, admin)
                .contentType("application/json")
                .content("""
                    {"title":"Test notice","content":"Example","role":"isClient"}
                    """))
            .andExpect(status().isCreated());
        int id = jdbc.queryForObject("SELECT MAX(id) FROM notifications",Integer.class);
        String path = "/api/notifications/me/" + id;
        mvc.perform(get("/api/notifications/me?size=5").header(HttpHeaders.AUTHORIZATION, client))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result.items[0].title").value("Test notice"))
            .andExpect(jsonPath("$.result.unreadCount").value(1));
        mvc.perform(get("/api/notifications/isClient").header(HttpHeaders.AUTHORIZATION, client))
            .andExpect(status().isForbidden());
        mvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, seller)).andExpect(status().isNotFound());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(path + "/read")
            .header(HttpHeaders.AUTHORIZATION, seller)).andExpect(status().isNotFound());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(path + "/read")
            .header(HttpHeaders.AUTHORIZATION, client)).andExpect(status().isOk()).andExpect(jsonPath("$.code").value("SUCCESS"));
        mvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, client))
            .andExpect(jsonPath("$.result.readAt").isNotEmpty()).andExpect(jsonPath("$.result.content").value("Example"));
    }
    @Test
    void rejectsInvalidRequestDataBeforeWritingToMySql() throws Exception {
        String clientToken = removalToken(insertCourtRemovalUser("isClient"));
        mvc.perform(post("/api/auth/register").contentType("application/json")
                .content("""
                    {"email":"not-an-email","password":"   ","role":"isClient"}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.result.errors[?(@.field == 'email')].message").value(org.hamcrest.Matchers.hasItem("Email không đúng định dạng")))
            .andExpect(jsonPath("$.result.errors[?(@.field == 'password')].message").value(org.hamcrest.Matchers.hasItem("Mật khẩu không được để trống")));

        mvc.perform(post("/api/notifications")
                .header(HttpHeaders.AUTHORIZATION, removalToken(insertCourtRemovalUser("isAdmin")))
                .contentType("application/json")
                .content("""
                    {"title":"%s","content":"Thông báo thử nghiệm"}
                    """.formatted("a".repeat(256))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.result.errors[0].reason").value("SIZE"))
            .andExpect(jsonPath("$.result.errors[0].params.max").value(255))
            .andExpect(jsonPath("$.result.errors[?(@.field == 'title')].message").value(org.hamcrest.Matchers.hasItem("Tiêu đề không được vượt quá 255 ký tự")));

        mvc.perform(post("/api/booking/book").header(HttpHeaders.AUTHORIZATION, clientToken).contentType("application/json")
                .content("""
                    {"user_id":1,"court_id":1,"booking_date":"2030-03-12","start_time":"16:30",
                     "end_time":"15:30","payment_method":"cash"}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Giờ kết thúc phải sau giờ bắt đầu"));

        mvc.perform(post("/api/orders/place-order").header(HttpHeaders.AUTHORIZATION, clientToken).contentType("application/json")
                .content("""
                    {"userId":1,"courtId":1,"productId":1,"quantity":0,"totalPrice":0}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.result.errors[?(@.field == 'quantity')]").isNotEmpty());

        mvc.perform(post("/api/reviews").header(HttpHeaders.AUTHORIZATION, clientToken).contentType("application/json")
                .content("""
                    {"id_customer":1,"id_courts":1,"rating":2.5}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        String email = UUID.randomUUID() + "@example.test";
        jdbc.update("INSERT INTO users (email, password, role, status) VALUES (?, 'fixture', 'isClient', 'actived')",
            email);
        long userId = jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, email);
        String token = tokens.issue(Map.of("id", userId));
        mvc.perform(put("/api/user/updateProfile/{id}", userId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType("application/json")
                .content("""
                    {"age":20.5}
                    """))
            .andExpect(status().isBadRequest());
        mvc.perform(put("/api/user/updateProfile/{id}", userId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType("application/json")
                .content("""
                    {"age":21}
                    """))
            .andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT age FROM users WHERE id = ?", Integer.class, userId)).isEqualTo(21);
    }

    @Test
    void enforcesAccountPermissionsUsingTheCurrentDatabaseRole() throws Exception {
        long client = insertCourtRemovalUser("isClient");
        long otherClient = insertCourtRemovalUser("isClient");
        long admin = insertCourtRemovalUser("isAdmin");
        String clientToken = removalToken(client);
        String adminToken = removalToken(admin);

        mvc.perform(get("/api/user/profile"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        mvc.perform(get("/api/user/profile").header(HttpHeaders.AUTHORIZATION, clientToken))
            .andExpect(status().isOk());
        mvc.perform(post("/api/user/search").header(HttpHeaders.AUTHORIZATION, clientToken))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/user/search").header(HttpHeaders.AUTHORIZATION, adminToken))
            .andExpect(status().isOk());

        mvc.perform(put("/api/user/updateProfile/{id}", client)
                .header(HttpHeaders.AUTHORIZATION, clientToken).contentType("application/json")
                .content("""
                    {"role":"isAdmin","status":"actived"}
                    """))
            .andExpect(status().isForbidden());
        assertThat(jdbc.queryForObject("SELECT role FROM users WHERE id = ?", String.class, client))
            .isEqualTo("isClient");

        mvc.perform(put("/api/user/changePassword/{id}", otherClient)
                .header(HttpHeaders.AUTHORIZATION, clientToken).contentType("application/json")
                .content("""
                    {"currentPassword":"current-test-value","newPassword":"new-test-value"}
                    """))
            .andExpect(status().isForbidden());

        mvc.perform(put("/api/user/updateProfile/{id}", client)
                .header(HttpHeaders.AUTHORIZATION, adminToken).contentType("application/json")
                .content("""
                    {"status":"noactive"}
                    """))
            .andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT status FROM users WHERE id = ?", String.class, client))
            .isEqualTo("noactive");
        mvc.perform(get("/api/user/profile").header(HttpHeaders.AUTHORIZATION, clientToken))
            .andExpect(status().isForbidden());
    }

    @Test
    void checksBookingPermissionsBeforeProcessingRequests() throws Exception {
        long client = insertCourtRemovalUser("isClient");
        long seller = insertCourtRemovalUser("isSeller");
        mvc.perform(post("/api/booking/book")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/booking/history/{user_id}", seller)
                .header(HttpHeaders.AUTHORIZATION, removalToken(client)))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/user/search").header(HttpHeaders.AUTHORIZATION, removalToken(seller)))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/courts/search")).andExpect(status().isOk());
    }

    @Test
    void usesDifferentRequestsForCreatingAndUpdatingCourts() throws Exception {
        String sellerToken = removalToken(insertCourtRemovalUser("isSeller"));
        mvc.perform(post("/api/courts/add").header(HttpHeaders.AUTHORIZATION, sellerToken).contentType("application/json")
                .content("""
                    {"price":100000}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.result.errors[?(@.field == 'name')]").isNotEmpty())
            .andExpect(jsonPath("$.result.errors[?(@.field == 'areaId')]").isNotEmpty())
            .andExpect(jsonPath("$.result.errors[?(@.field == 'fieldTypeId')]").isNotEmpty());

        String key = UUID.randomUUID().toString();
        jdbc.update("INSERT INTO areas (name) VALUES (?)", key);
        jdbc.update("INSERT INTO field_types (type) VALUES (?)", key);
        int areaId = jdbc.queryForObject("SELECT id FROM areas WHERE name = ?", Integer.class, key);
        int fieldTypeId = jdbc.queryForObject("SELECT id FROM field_types WHERE type = ?", Integer.class, key);

        mvc.perform(post("/api/courts/add").header(HttpHeaders.AUTHORIZATION, sellerToken).contentType("application/json")
                .content("""
                    {"name":"%s","id_areas":%d,"id_field_types":%d,"price":100000,"image":"court.png"}
                    """.formatted(key, areaId, fieldTypeId)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.result.id").isNumber());

        int courtId = jdbc.queryForObject("SELECT id FROM courts WHERE name = ?", Integer.class, key);
        mvc.perform(put("/api/courts/update/{id}", courtId).header(HttpHeaders.AUTHORIZATION, sellerToken).contentType("application/json")
                .content("""
                    {"price":150000,"image":null}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.result.price").value(150000));
        var updated = jdbc.queryForMap("SELECT name, price, image FROM courts WHERE id = ?", courtId);
        assertThat(updated).containsEntry("name", key).containsEntry("image", null);
        assertThat((BigDecimal) updated.get("price")).isEqualByComparingTo("150000");

        mvc.perform(put("/api/courts/update/{id}", courtId).header(HttpHeaders.AUTHORIZATION, sellerToken).contentType("application/json")
                .content("""
                    {"name":"   "}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.result.errors[?(@.field == 'name')]").isNotEmpty());
    }

    @Test
    void enforcesBookingTimeAndPreservesOrdersWhenTheirCourtIsDeleted() {
        String key = UUID.randomUUID().toString();
        String email = key + "@example.test";
        jdbc.update("INSERT INTO users (email, password) VALUES (?, 'fixture')", email);
        jdbc.update("INSERT INTO areas (name) VALUES (?)", key);
        jdbc.update("INSERT INTO field_types (type) VALUES (?)", key);
        jdbc.update("INSERT INTO products (name, price, quantity) VALUES (?, 100000, 2)", key);
        int userId = jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Integer.class, email);
        int areaId = jdbc.queryForObject("SELECT id FROM areas WHERE name = ?", Integer.class, key);
        int fieldTypeId = jdbc.queryForObject("SELECT id FROM field_types WHERE type = ?", Integer.class, key);
        int productId = jdbc.queryForObject("SELECT id FROM products WHERE name = ?", Integer.class, key);
        jdbc.update("INSERT INTO courts (name, id_areas, id_field_types, id_users) VALUES (?, ?, ?, ?)",
            key, areaId, fieldTypeId, userId);
        int courtId = jdbc.queryForObject("SELECT id FROM courts WHERE name = ?", Integer.class, key);

        assertThatThrownBy(() -> jdbc.update("""
            INSERT INTO bookings (user_id, court_id, booking_date, start_time, end_time, payment_method, total_amount)
            VALUES (?, ?, '2030-03-12', '16:30', '15:30', 'cash', 100000)
            """, userId, courtId)).hasMessageContaining("chk_bookings_time");
        assertThatThrownBy(() -> jdbc.update("""
            INSERT INTO orders (user_id, court_id, product_id, quantity, total_price)
            VALUES (?, ?, ?, 0, 0)
            """, userId, courtId, productId)).hasMessageContaining("chk_orders_quantity");

        jdbc.update("""
            INSERT INTO orders (user_id, court_id, product_id, quantity, total_price)
            VALUES (?, ?, ?, 1, 100000)
            """, userId, courtId, productId);
        jdbc.update("DELETE FROM courts WHERE id = ?", courtId);
        var order = jdbc.queryForMap("SELECT court_id, quantity FROM orders WHERE user_id = ?", userId);
        assertThat(order).containsEntry("court_id", null).containsEntry("quantity", 1);
    }

    @Test
    void deletesCourtWithOnlyPastBookingsAndKeepsTheHistory() throws Exception {
        long admin = insertCourtRemovalUser("isAdmin");
        long customer = insertCourtRemovalUser("isClient");
        int court = insertCourtForRemoval();
        insertCourtRemovalBooking(court, customer, courtRemovalToday().minusDays(1), "final");

        mvc.perform(delete("/api/courts/delete/{id}", court)
                .header(HttpHeaders.AUTHORIZATION, removalToken(admin)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.result.upcomingBookings").value(0));

        mvc.perform(get("/api/courts/{id}", court)).andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("SELECT status FROM bookings WHERE court_id = ?", String.class, court))
            .isEqualTo("final");
        assertThat(jdbc.queryForObject("SELECT deleted_at IS NOT NULL FROM courts WHERE id = ?",
            Boolean.class, court)).isTrue();
    }

    @Test
    void cancelsUpcomingBookingsOnlyAfterConfirmationAndNotifiesTheirOwners() throws Exception {
        long admin = insertCourtRemovalUser("isAdmin");
        long buyer = insertCourtRemovalUser("isClient");
        long other = insertCourtRemovalUser("isClient");
        int court = insertCourtForRemoval();
        LocalDate date = courtRemovalToday();
        int past = insertCourtRemovalBooking(court, buyer, date.minusDays(1), "approved");
        int paid = insertCourtRemovalBooking(court, buyer, date.plusDays(1), "final");
        int pending = insertCourtRemovalBooking(court, other, date.plusDays(2), "pending");

        mvc.perform(delete("/api/courts/delete/{id}", court)).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/courts/delete/{id}", court)
                .header(HttpHeaders.AUTHORIZATION, removalToken(other)))
            .andExpect(status().isForbidden());
        mvc.perform(delete("/api/courts/delete/{id}", court)
                .header(HttpHeaders.AUTHORIZATION, removalToken(admin)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("COURT_HAS_BOOKINGS"))
            .andExpect(jsonPath("$.result.upcomingBookings").value(2))
            .andExpect(jsonPath("$.result.paidBookings").value(1));
        assertThat(jdbc.queryForObject("SELECT status FROM bookings WHERE id = ?", String.class, pending))
            .isEqualTo("pending");

        mvc.perform(delete("/api/courts/delete/{id}", court)
                .header(HttpHeaders.AUTHORIZATION, removalToken(admin))
                .param("confirmedBookingCount", "2").param("confirmedPaidCount", "0"))
            .andExpect(status().isConflict());
        mvc.perform(delete("/api/courts/delete/{id}", court)
                .header(HttpHeaders.AUTHORIZATION, removalToken(admin))
                .param("confirmedBookingCount", "2").param("confirmedPaidCount", "1"))
            .andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT status FROM bookings WHERE id = ?", String.class, past))
            .isEqualTo("approved");
        assertThat(jdbc.queryForObject("SELECT status_before_court_cancellation FROM bookings WHERE id = ?",
            String.class, paid)).isEqualTo("final");

        mvc.perform(get("/api/booking/my-court-cancellations")
                .header(HttpHeaders.AUTHORIZATION, removalToken(buyer)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.result.length()").value(1))
            .andExpect(jsonPath("$.result[0].bookingId").value(paid))
            .andExpect(jsonPath("$.result[0].paid").value(true));
        mvc.perform(get("/api/booking/my-court-cancellations")
                .header(HttpHeaders.AUTHORIZATION, removalToken(other)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.result.length()").value(1))
            .andExpect(jsonPath("$.result[0].bookingId").value(pending));
        mvc.perform(post("/api/booking/book").header(HttpHeaders.AUTHORIZATION, removalToken(buyer)).contentType("application/json")
                .content("""
                    {"user_id":%d,"court_id":%d,"booking_date":"%s","start_time":"09:00",
                     "end_time":"10:00","payment_method":"cash"}
                    """.formatted(buyer, court, date.plusDays(3))))
            .andExpect(status().isConflict());
    }

    @Test
    void dispatchToActiveAccountsAndEnforceSellerScope() throws Exception {
        String admin = removalToken(insertCourtRemovalUser("isAdmin"));
        long owner = insertCourtRemovalUser("isSeller");
        String seller = removalToken(owner);
        long customer = insertCourtRemovalUser("isClient");
        long other = insertCourtRemovalUser("isClient");
        long inactive = insertCourtRemovalUser("isClient");
        jdbc.update("UPDATE users SET status='active',email='customer-test@example.test',username='Customer Test' WHERE id=?",customer);
        jdbc.update("UPDATE users SET status='noactive' WHERE id=?",inactive);
        int court = insertCourtForRemoval();
        jdbc.update("UPDATE courts SET id_users=? WHERE id=?",owner,court);
        insertCourtRemovalBooking(court,customer,LocalDate.now().plusDays(4),"approved");
        mvc.perform(get("/api/notifications/recipients?email=STOMER-test").header(HttpHeaders.AUTHORIZATION,seller))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result[0].id").value(customer));
        mvc.perform(get("/api/notifications/recipients?email=example.test").header(HttpHeaders.AUTHORIZATION,seller))
            .andExpect(jsonPath("$.result.length()").value(1));
        String payload = """
            {"title":"Campaign","content":"Message","type":"PROMOTION","userIds":[%d,%d]}
            """;
        mvc.perform(post("/api/notifications").header(HttpHeaders.AUTHORIZATION,seller)
                .contentType("application/json").content(payload.formatted(customer,other)))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/notifications").header(HttpHeaders.AUTHORIZATION,admin)
                .contentType("application/json").content(payload.formatted(customer,inactive)))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/notifications").header(HttpHeaders.AUTHORIZATION,seller)
                .contentType("application/json").content(payload.formatted(customer,customer)))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.result.recipientCount").value(1));
        mvc.perform(post("/api/notifications").header(HttpHeaders.AUTHORIZATION,admin)
                .contentType("application/json").content("""
                    {"title":"Groups","content":"Message","roles":["isSeller","isClient"]}
                    """))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.result.recipientCount").value(
                jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE role IN ('isSeller','isClient') AND status IN ('active','actived')",Integer.class)));
        mvc.perform(get("/api/notifications/sent").header(HttpHeaders.AUTHORIZATION,seller))
            .andExpect(jsonPath("$.result.total").value(1)).andExpect(jsonPath("$.result.items[0].recipientCount").value(1));
        mvc.perform(get("/api/notifications/me/unread-count").header(HttpHeaders.AUTHORIZATION,removalToken(customer)))
            .andExpect(jsonPath("$.result").value(2));

        int campaign = jdbc.queryForObject("SELECT id FROM notifications WHERE title='Campaign' AND created_by=?", Integer.class, owner);
        int groups = jdbc.queryForObject("SELECT MAX(id) FROM notifications WHERE title='Groups'", Integer.class);
        var date = LocalDate.of(2026, 12, 23);
        var zone = ZoneId.of("Asia/Ho_Chi_Minh");
        // Both sides of midnight in Vietnam, independent of JVM/DB session time zones.
        long boundary = date.plusDays(1).atStartOfDay(zone).toEpochSecond();
        jdbc.update("UPDATE notifications SET created_at=FROM_UNIXTIME(?) WHERE id=?", boundary - 1, campaign);
        jdbc.update("UPDATE notifications SET created_at=FROM_UNIXTIME(?) WHERE id=?", boundary, groups);

        String recipientsPath = "/api/notifications/sent/" + campaign + "/recipients";
        mvc.perform(get(recipientsPath).header(HttpHeaders.AUTHORIZATION,seller))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result.total").value(1))
            .andExpect(jsonPath("$.result.items[0].username").value("Customer Test"))
            .andExpect(jsonPath("$.result.items[0].email").value("customer-test@example.test"));
        mvc.perform(get(recipientsPath).header(HttpHeaders.AUTHORIZATION,admin))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result.items[0].id").value(customer));
        long otherSeller = insertCourtRemovalUser("isSeller");
        mvc.perform(get(recipientsPath).header(HttpHeaders.AUTHORIZATION,removalToken(otherSeller)))
            .andExpect(status().isNotFound());
        mvc.perform(get(recipientsPath).header(HttpHeaders.AUTHORIZATION,removalToken(customer)))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/notifications/sent/" + groups + "/recipients").header(HttpHeaders.AUTHORIZATION,seller))
            .andExpect(status().isNotFound());

        mvc.perform(get("/api/notifications/sent").header(HttpHeaders.AUTHORIZATION,admin)
                .param("type","PROMOTION").param("audience","ACCOUNT").param("keyword","CUSTOMER-TEST@EXAMPLE.TEST")
                .param("fromDate",date.toString()).param("toDate",date.toString()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result.total").value(1))
            .andExpect(jsonPath("$.result.items[0].id").value(campaign));
        mvc.perform(get("/api/notifications/sent").header(HttpHeaders.AUTHORIZATION,seller)
                .param("keyword","STOMER-test"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result.total").value(0));
        mvc.perform(get("/api/notifications/sent").header(HttpHeaders.AUTHORIZATION,seller)
                .param("keyword","Customer Test"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result.total").value(0));
        mvc.perform(get("/api/notifications/sent").header(HttpHeaders.AUTHORIZATION,seller)
                .param("keyword","ampai"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result.items[0].id").value(campaign));
        mvc.perform(get("/api/notifications/sent").header(HttpHeaders.AUTHORIZATION,seller)
                .param("keyword","essag"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result.items[0].id").value(campaign));
        String suggestPath = "/api/notifications/sent/recipient-emails";
        mvc.perform(get(suggestPath).header(HttpHeaders.AUTHORIZATION,seller).param("email","STOMER-test"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result.length()").value(1))
            .andExpect(jsonPath("$.result[0].email").value("customer-test@example.test"));
        mvc.perform(get(suggestPath).header(HttpHeaders.AUTHORIZATION,admin).param("email","STOMER-test"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result[0].id").value(customer));
        mvc.perform(get(suggestPath).header(HttpHeaders.AUTHORIZATION,removalToken(otherSeller)).param("email","example.test"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result.length()").value(0));
        mvc.perform(get(suggestPath).header(HttpHeaders.AUTHORIZATION,removalToken(customer)).param("email","example.test"))
            .andExpect(status().isForbidden());
        mvc.perform(get(suggestPath).header(HttpHeaders.AUTHORIZATION,seller).param("email","a"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result.length()").value(0));
        mvc.perform(get("/api/notifications/sent").header(HttpHeaders.AUTHORIZATION,admin)
                .param("audience","CLIENT").param("keyword","Groups")
                .param("fromDate",date.plusDays(1).toString()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result.total").value(1))
            .andExpect(jsonPath("$.result.items[0].id").value(groups));
        mvc.perform(get("/api/notifications/sent").header(HttpHeaders.AUTHORIZATION,admin)
                .param("keyword","Message").param("sort","OLDEST").param("size","1"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result.total").value(2))
            .andExpect(jsonPath("$.result.items[0].id").value(campaign));
        mvc.perform(get("/api/notifications/sent").header(HttpHeaders.AUTHORIZATION,admin)
                .param("keyword","Message").param("sort","NEWEST").param("size","1").param("page","1"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result.items[0].id").value(campaign));
        mvc.perform(get("/api/notifications/sent").header(HttpHeaders.AUTHORIZATION,seller)
                .param("keyword","Groups"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result.total").value(0));
        mvc.perform(get("/api/notifications/sent").header(HttpHeaders.AUTHORIZATION,admin)
                .param("fromDate",date.plusDays(1).toString()).param("toDate",date.toString()))
            .andExpect(status().isBadRequest());
    }

    @Test
    void sentHistoryDefaultsToNewestWithoutDateRestriction() throws Exception {
        long seller = insertCourtRemovalUser("isSeller");
        jdbc.update("""
            INSERT INTO notifications (title,content,type,role,created_by,created_at)
            VALUES ('Later date','Content','PROMOTION','isClient',?, '2025-02-12 10:00:00'),
                   ('Earlier date','Content','TOURNAMENT','isClient',?, '2025-01-10 10:00:00')
            """, seller, seller);
        // Sort by the actual creation time, even if the newer database ID has an older timestamp.
        mvc.perform(get("/api/notifications/sent").header(HttpHeaders.AUTHORIZATION,removalToken(seller))
                .param("page","0").param("size","10").param("sort","NEWEST"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.result.total").value(2))
            .andExpect(jsonPath("$.result.items[0].title").value("Later date"))
            .andExpect(jsonPath("$.result.items[1].title").value("Earlier date"));
    }


    @Test
    void customNoticeKeepsItsLabelAndSellerRecipientScope() throws Exception {
        long seller = insertCourtRemovalUser("isSeller");
        long admin = insertCourtRemovalUser("isAdmin");
        long buyer = insertCourtRemovalUser("isClient");
        long outsider = insertCourtRemovalUser("isClient");
        int court = insertCourtForRemoval();
        jdbc.update("UPDATE courts SET id_users=? WHERE id=?", seller, court);
        insertCourtRemovalBooking(court, buyer, courtRemovalToday().plusDays(1), "pending");
        String payload = """
            {"title":"Test notice","content":"Custom content","type":"CUSTOM_NOTI","customTypeName":"Lịch thi đấu","userIds":[%d]}
            """;
        mvc.perform(post("/api/notifications").header("Authorization", removalToken(seller))
                .contentType("application/json").content(payload.formatted(buyer)))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.result.recipientCount").value(1));
        int id = jdbc.queryForObject("SELECT MAX(id) FROM notifications", Integer.class);
        mvc.perform(get("/api/notifications/me/{id}", id).header("Authorization", removalToken(buyer)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result.type").value("CUSTOM_NOTI"))
            .andExpect(jsonPath("$.result.customTypeName").value("Lịch thi đấu"));
        mvc.perform(get("/api/notifications/sent").header("Authorization", removalToken(seller)).param("type","CUSTOM_NOTI"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result.items[0].customTypeName").value("Lịch thi đấu"));
        mvc.perform(post("/api/notifications").header("Authorization", removalToken(seller))
                .contentType("application/json").content(payload.formatted(outsider)))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/notifications").header("Authorization", removalToken(admin))
                .contentType("application/json").content(payload.formatted(outsider).replace("Lịch thi đấu","   ")))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/notifications").header("Authorization", removalToken(admin))
                .contentType("application/json").content(payload.formatted(outsider)))
            .andExpect(status().isCreated());
    }

    @Test
    void cancellationNotifiesBothPartiesAndFreesTheSlot() throws Exception {
        long seller = insertCourtRemovalUser("isSeller");
        long buyer = insertCourtRemovalUser("isClient");
        long outsider = insertCourtRemovalUser("isClient");
        int court = insertCourtForRemoval();
        jdbc.update("UPDATE courts SET id_users=? WHERE id=?", seller,court);
        LocalDate date = courtRemovalToday().plusDays(1);
        int booking = insertCourtRemovalBooking(court,buyer,date,"pending");
        String path = "/api/booking/" + booking + "/update-status";
        mvc.perform(put(path).header("Authorization",removalToken(outsider))
                .contentType("application/json").content("{\"status\":\"rejected\"}"))
            .andExpect(status().isConflict());
        mvc.perform(put(path).header("Authorization",removalToken(buyer))
                .contentType("application/json").content("{\"status\":\"rejected\"}"))
            .andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT status FROM bookings WHERE id=?",String.class,booking))
            .isEqualTo("cancelled_by_customer");
        assertThat(notified("BOOKING_CANCELLED_BY_CUSTOMER",seller)).isEqualTo(1);
        assertThat(notified("BOOKING_CANCELLED_BY_CUSTOMER",buyer)).isEqualTo(1);
        mvc.perform(put(path).header("Authorization",removalToken(buyer))
                .contentType("application/json").content("{\"status\":\"rejected\"}"))
            .andExpect(status().isConflict());
        mvc.perform(get("/api/booking/court/{id}",court).header("Authorization",removalToken(buyer)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result").isEmpty());
        mvc.perform(post("/api/booking/book").header("Authorization",removalToken(outsider)).contentType("application/json")
                .content("""
                    {"user_id":%d,"court_id":%d,"booking_date":"%s","start_time":"09:00","end_time":"10:00","payment_method":"cash"}
                    """.formatted(outsider,court,date)))
            .andExpect(status().isOk());
    }

    @Test
    void suspensionReviewAndTournamentNotifyTheCorrectAudience() throws Exception {
        long seller = insertCourtRemovalUser("isSeller");
        long buyer = insertCourtRemovalUser("isClient");
        long admin = insertCourtRemovalUser("isAdmin");
        int court = insertCourtForRemoval();
        jdbc.update("UPDATE courts SET id_users=?,status='active' WHERE id=?",seller,court);
        insertCourtRemovalBooking(court,buyer,courtRemovalToday().plusDays(1),"approved");
        for (int i=0;i<2;i++) {
            mvc.perform(put("/api/courts/update/{id}",court).header("Authorization",removalToken(seller))
                    .contentType("application/json").content("{\"status\":\"inactive\"}"))
                .andExpect(status().isOk());
        }
        assertThat(notified("COURT_SUSPENDED",seller)).isEqualTo(1);
        assertThat(notified("COURT_SUSPENDED",buyer)).isEqualTo(1);
        mvc.perform(post("/api/booking/book").header("Authorization",removalToken(buyer)).contentType("application/json")
                .content("""
                    {"user_id":%d,"court_id":%d,"booking_date":"%s","start_time":"11:00","end_time":"12:00","payment_method":"cash"}
                    """.formatted(buyer,court,courtRemovalToday().plusDays(2))))
            .andExpect(status().isConflict());
        mvc.perform(post("/api/reviews").header("Authorization",removalToken(buyer)).contentType("application/json")
                .content("""
                    {"id_customer":%d,"id_courts":%d,"rating":5,"review_text":"Test review"}
                    """.formatted(buyer,court)))
            .andExpect(status().isOk());
        assertThat(notified("REVIEW_CREATED",seller)).isEqualTo(1);
        mvc.perform(post("/api/tournaments").header("Authorization",removalToken(seller)).contentType("application/json")
                .content("""
                    {"name":"Test tournament","teams":4,"id_users":%d,"approval_status":"pending"}
                    """.formatted(seller)))
            .andExpect(status().isOk());
        assertThat(notified("TOURNAMENT_PENDING_APPROVAL",admin)).isEqualTo(1);
        assertThat(notified("TOURNAMENT_PENDING_APPROVAL",buyer)).isZero();
    }

    @Autowired
    private com.goalguard.backend.service.content.NotificationService notices;

    @Test
    void paymentEventsAreDeduplicatedByVerifiedTransactionReference() {
        long buyer = insertCourtRemovalUser("isClient");
        int court = insertCourtForRemoval();
        int booking = insertCourtRemovalBooking(court,buyer,courtRemovalToday().plusDays(1),"pending");
        notices.paymentFailed(booking,true,"fixture-attempt-1");
        notices.paymentFailed(booking,true,"fixture-attempt-1");
        notices.paymentFailed(booking,true,"fixture-attempt-2");
        // Simulate a refund already confirmed by the provider; no gateway call is made.
        notices.refundSucceeded(booking,true,"fixture-refund-1");
        notices.refundSucceeded(booking,true,"fixture-refund-1");
        assertThat(notified("PAYMENT_FAILED",buyer)).isEqualTo(2);
        assertThat(notified("REFUND_SUCCESS",buyer)).isEqualTo(1);
    }

    private long notified(String type, long user) {
        return jdbc.queryForObject("""
            SELECT COUNT(*) FROM notification_recipients r JOIN notifications n ON n.id=r.notification_id
            WHERE n.type=? AND r.user_id=?
            """,Long.class,type,user);
    }


    @Test
    void validatesInheritedPaginationFieldsForNotificationEndpoints() throws Exception {
        String token = removalToken(insertCourtRemovalUser("isAdmin"));
        for (String path : new String[]{"/api/notifications/me", "/api/notifications/sent",
                "/api/notifications/sent/1/recipients"}) {
            mvc.perform(get(path).header("Authorization", token).param("page", "-1").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.result.errors[?(@.field == 'page')]").isNotEmpty())
                .andExpect(jsonPath("$.result.errors[?(@.field == 'size')]").isNotEmpty());
        }
    }

    private long insertCourtRemovalUser(String role) {
        String email = UUID.randomUUID() + "@example.test";
        jdbc.update("INSERT INTO users (email, password, role, status) VALUES (?, 'fixture', ?, 'actived')",
            email, role);
        return jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, email);
    }

    private int insertCourtForRemoval() {
        String key = UUID.randomUUID().toString();
        jdbc.update("INSERT INTO areas (name) VALUES (?)", key);
        jdbc.update("INSERT INTO field_types (type) VALUES (?)", key);
        int area = jdbc.queryForObject("SELECT id FROM areas WHERE name = ?", Integer.class, key);
        int fieldType = jdbc.queryForObject("SELECT id FROM field_types WHERE type = ?", Integer.class, key);
        jdbc.update("INSERT INTO courts (name, id_areas, id_field_types, price) VALUES (?, ?, ?, 100000)",
            key, area, fieldType);
        return jdbc.queryForObject("SELECT id FROM courts WHERE name = ?", Integer.class, key);
    }

    private int insertCourtRemovalBooking(int court, long user, LocalDate date, String status) {
        jdbc.update("""
            INSERT INTO bookings (user_id, court_id, booking_date, start_time, end_time, payment_method, total_amount, status)
            VALUES (?, ?, ?, '09:00', '10:00', 'cash', 100000, ?)
            """, user, court, date, status);
        return jdbc.queryForObject("SELECT id FROM bookings WHERE court_id = ? AND booking_date = ?",
            Integer.class, court, date);
    }

    private static LocalDate courtRemovalToday() {
        return LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
    }

    private String removalToken(long userId) {
        return "Bearer " + tokens.issue(Map.of("id", userId));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void simultaneousBookingsOnlyReserveTheSlotOnce() throws Exception {
        String suffix = UUID.randomUUID().toString();
        jdbc.update("INSERT INTO users (email, password, role, status) VALUES (?, 'fixture', 'isClient', 'actived')", suffix + "@example.test");
        jdbc.update("INSERT INTO areas (name) VALUES (?)", suffix);
        jdbc.update("INSERT INTO field_types (type) VALUES (?)", suffix);
        int user = jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Integer.class, suffix + "@example.test");
        int area = jdbc.queryForObject("SELECT id FROM areas WHERE name = ?", Integer.class, suffix);
        int fieldType = jdbc.queryForObject("SELECT id FROM field_types WHERE type = ?", Integer.class, suffix);
        jdbc.update("INSERT INTO courts (name, id_areas, id_field_types, id_users, price) VALUES (?, ?, ?, ?, 100000)",
            suffix, area, fieldType, user);
        int court = jdbc.queryForObject("SELECT id FROM courts WHERE name = ?", Integer.class, suffix);

        var executor = Executors.newFixedThreadPool(2);
        try {
            var ready = new CountDownLatch(2);
            var start = new CountDownLatch(1);
            Callable<String> placeBooking = () -> {
                ready.countDown();
                if (!start.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Timed out waiting for both requests");
                }
                return mvc.perform(post("/api/booking/book").header(HttpHeaders.AUTHORIZATION, removalToken(user)).contentType("application/json")
                        .content("""
                            {"user_id":%d,"court_id":%d,"booking_date":"2030-03-12","start_time":"15:30",
                             "end_time":"16:30","payment_method":"cash","total_amount":1}
                            """.formatted(user, court)))
                    .andExpect(status().is(org.hamcrest.Matchers.isOneOf(200, 409)))
                    .andReturn().getResponse().getContentAsString();
            };
            var first = executor.submit(placeBooking);
            var second = executor.submit(placeBooking);
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            assertThat(new String[]{first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS)})
                .anyMatch(body -> body.contains("BOOKING_TIME_CONFLICT"))
                .anyMatch(body -> body.contains("total_amount"));
            assertThat(jdbc.queryForList("SELECT total_amount FROM bookings WHERE court_id = ?", BigDecimal.class, court))
                .containsExactly(new BigDecimal("112500.00"));
        } finally {
            executor.shutdownNow();
            jdbc.update("DELETE FROM bookings WHERE court_id = ?", court);
            jdbc.update("DELETE FROM courts WHERE id = ?", court);
            jdbc.update("DELETE FROM field_types WHERE id = ?", fieldType);
            jdbc.update("DELETE FROM areas WHERE id = ?", area);
            jdbc.update("DELETE FROM users WHERE id = ?", user);
        }
    }
}
