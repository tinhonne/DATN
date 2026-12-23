package com.goalguard.backend.order;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import com.goalguard.backend.auth.LegacyToken;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@EnabledIfEnvironmentVariable(named = "GOALGUARD_INTEGRATION_DB_URL", matches = ".+")
class OrderMySqlIntegrationTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private LegacyToken tokens;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ObjectMapper json;

    private String buyerName;
    private String courtName;
    private String productName;
    private int buyerId;
    private int ownerId;
    private int courtId;
    private int productId;

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", () -> System.getenv("GOALGUARD_INTEGRATION_DB_URL"));
        properties.add("GOALGUARD_JWT_SECRET", () -> "goalguard-local-test-secret");
    }

    @BeforeEach
    void insertOrderFixtures() {
        String key = UUID.randomUUID().toString();
        buyerName = "Buyer " + key;
        courtName = "Court " + key;
        productName = "Product " + key;
        buyerId = createUser("buyer-" + key + "@example.test", buyerName, "isClient");
        ownerId = createUser("owner-" + key + "@example.test", "Owner " + key, "isSeller");

        jdbc.update("INSERT INTO areas (name) VALUES (?)", key);
        jdbc.update("INSERT INTO field_types (type) VALUES (?)", key);
        int areaId = jdbc.queryForObject("SELECT id FROM areas WHERE name = ?", Integer.class, key);
        int fieldTypeId = jdbc.queryForObject("SELECT id FROM field_types WHERE type = ?", Integer.class, key);
        jdbc.update("INSERT INTO courts (name, id_areas, id_field_types, id_users) VALUES (?, ?, ?, ?)",
                courtName, areaId, fieldTypeId, ownerId);
        courtId = jdbc.queryForObject("SELECT id FROM courts WHERE name = ?", Integer.class, courtName);

        jdbc.update("INSERT INTO products (name, price, quantity) VALUES (?, ?, ?)",
                productName, new BigDecimal("125.50"), 3);
        productId = jdbc.queryForObject("SELECT id FROM products WHERE name = ?", Integer.class, productName);
    }

    @Test
    void persistsAnOrderAndKeepsTheLegacyJsonForEachView() throws Exception {
        String response = mvc.perform(post("/api/orders/place-order").header("Authorization", token(buyerId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(placeRequest("251.00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Đặt dịch vụ thành công"))
                .andReturn().getResponse().getContentAsString();
        int orderId = json.readTree(response).get("result").get("orderId").asInt();
        assertThat(orderId).isPositive();

        String createdAt = jdbc.queryForObject("SELECT created_at FROM orders WHERE id = ?",
                (row, index) -> row.getTimestamp(1).toInstant().toString(), orderId);
        mvc.perform(get("/api/orders/{id}", orderId).header("Authorization", token(buyerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.total_price").value("251.00"))
                .andExpect(jsonPath("$.result.created_at").value(createdAt))
                .andExpect(jsonPath("$.result.status").value("pending"))
                .andExpect(jsonPath("$.result.court_name").doesNotExist());

        mvc.perform(get("/api/orders/order-history/{userId}", buyerId).header("Authorization", token(buyerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result[0].id").value(orderId))
                .andExpect(jsonPath("$.result[0].user_id").value(buyerId))
                .andExpect(jsonPath("$.result[0].court_name").value(courtName))
                .andExpect(jsonPath("$.result[0].product_name").value(productName))
                .andExpect(jsonPath("$.result[0].created_at").value(createdAt));
        mvc.perform(get("/api/orders/user/{userId}", ownerId).header("Authorization", token(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result[0].id").value(orderId))
                .andExpect(jsonPath("$.result[0].user_name").value(buyerName))
                .andExpect(jsonPath("$.result[0].product_name").value(productName))
                .andExpect(jsonPath("$.result[0].total_price").value("251.00"));

        mvc.perform(put("/api/orders/{id}/update-status", orderId).header("Authorization", token(ownerId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"approved"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.success").value(true));
        mvc.perform(get("/api/orders/{id}", orderId).header("Authorization", token(buyerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.status").value("approved"));
    }

    @Test
    void rejectsAnOutdatedPriceWithoutInsertingAnOrder() throws Exception {
        mvc.perform(post("/api/orders/place-order").header("Authorization", token(buyerId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(placeRequest("1.00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Giá sản phẩm đã thay đổi"));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM orders WHERE user_id = ?", Integer.class, buyerId))
                .isZero();
    }

    private String token(int userId) {
        return "Bearer " + tokens.issue(Map.of("id", userId));
    }

    private int createUser(String email, String username, String role) {
        jdbc.update("INSERT INTO users (email, username, password, role, status) VALUES (?, ?, 'fixture', ?, 'actived')", email, username, role);
        return jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Integer.class, email);
    }

    private String placeRequest(String totalPrice) {
        return """
                {"userId":%d,"courtId":%d,"productId":%d,"quantity":2,"totalPrice":%s,"paymentMethod":"cash"}
                """.formatted(buyerId, courtId, productId, totalPrice);
    }
}
