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

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", () -> System.getenv("GOALGUARD_INTEGRATION_DB_URL"));
        properties.add("GOALGUARD_JWT_SECRET", () -> "goalguard-local-test-secret");
    }

    @Test
    void distinguishesUnreviewedCourtFromMissingCourt() throws Exception {
        int court = insertCourtForRemoval();
        mvc.perform(get("/api/reviews/{id}", court))
            .andExpect(status().isOk())
            .andExpect(content().json("[]"));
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
            .andExpect(jsonPath("$[0].name").value(area));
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
            .andExpect(jsonPath("$.status").value("noactive"))
            .andExpect(jsonPath("$.password").doesNotExist());
        mvc.perform(post("/api/auth/login").contentType("application/json")
                .content("""
                    {"email":"%s","password":"test-password"}
                    """.formatted(email)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isString())
            .andExpect(jsonPath("$.user.role").value("isClient"))
            .andExpect(jsonPath("$.user.password").doesNotExist());
    }

    @Test
    void supportsRoleNotificationsOnTheImportedSchema() throws Exception {
        mvc.perform(post("/api/notifications")
                .header(HttpHeaders.AUTHORIZATION, removalToken(insertCourtRemovalUser("isAdmin")))
                .contentType("application/json")
                .content("""
                    {"title":"Test notice","content":"Example","role":"isClient"}
                    """))
            .andExpect(status().isCreated());
        mvc.perform(get("/api/notifications/isClient").header(HttpHeaders.AUTHORIZATION, removalToken(insertCourtRemovalUser("isClient"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].title").value("Test notice"));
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
            .andExpect(jsonPath("$.id").isNumber());

        int courtId = jdbc.queryForObject("SELECT id FROM courts WHERE name = ?", Integer.class, key);
        mvc.perform(put("/api/courts/update/{id}", courtId).header(HttpHeaders.AUTHORIZATION, sellerToken).contentType("application/json")
                .content("""
                    {"price":150000,"image":null}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.price").value(150000));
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
            .andExpect(jsonPath("$.upcomingBookings").value(0));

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
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].bookingId").value(paid))
            .andExpect(jsonPath("$[0].paid").value(true));
        mvc.perform(get("/api/booking/my-court-cancellations")
                .header(HttpHeaders.AUTHORIZATION, removalToken(other)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].bookingId").value(pending));
        mvc.perform(post("/api/booking/book").header(HttpHeaders.AUTHORIZATION, removalToken(buyer)).contentType("application/json")
                .content("""
                    {"user_id":%d,"court_id":%d,"booking_date":"%s","start_time":"09:00",
                     "end_time":"10:00","payment_method":"cash"}
                    """.formatted(buyer, court, date.plusDays(3))))
            .andExpect(status().isConflict());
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
