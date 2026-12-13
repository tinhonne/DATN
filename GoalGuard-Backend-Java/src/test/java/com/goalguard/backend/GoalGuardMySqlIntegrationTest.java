package com.goalguard.backend;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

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

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", () -> System.getenv("GOALGUARD_INTEGRATION_DB_URL"));
        properties.add("GOALGUARD_JWT_SECRET", () -> "goalguard-local-test-secret");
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
        mvc.perform(post("/api/notifications").contentType("application/json")
                .content("""
                    {"title":"Test notice","content":"Example","role":"isClient"}
                    """))
            .andExpect(status().isCreated());
        mvc.perform(get("/api/notifications/isClient"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].title").value("Test notice"));
    }
}
