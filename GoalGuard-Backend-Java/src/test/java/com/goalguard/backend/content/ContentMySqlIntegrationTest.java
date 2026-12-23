package com.goalguard.backend.content;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.goalguard.backend.auth.LegacyToken;
import java.util.Map;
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

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@EnabledIfEnvironmentVariable(named = "GOALGUARD_INTEGRATION_DB_URL", matches = ".+")
class ContentMySqlIntegrationTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private LegacyToken tokens;

    @Autowired
    private JdbcTemplate jdbc;

    private String adminToken() {
        String email = UUID.randomUUID() + "@example.test";
        jdbc.update("INSERT INTO users (email, password, role, status) VALUES (?, 'fixture', 'isAdmin', 'actived')", email);
        Long id = jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, email);
        return "Bearer " + tokens.issue(Map.of("id", id));
    }

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", () -> System.getenv("GOALGUARD_INTEGRATION_DB_URL"));
        properties.add("GOALGUARD_JWT_SECRET", () -> "goalguard-local-test-secret");
    }

    @Test
    void readsAndUpdatesNewsUsingTheImportedSchema() throws Exception {
        String token = adminToken();
        String name = "Test news " + UUID.randomUUID();
        String description = "long news text ".repeat(30);
        mvc.perform(post("/api/news").header("Authorization", token).contentType("application/json")
                .content("""
                    {"name":"%s","description":"%s","image":"original.png"}
                    """.formatted(name, description)))
            .andExpect(status().isOk());
        mvc.perform(get("/api/news/search").param("query", name))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.result[0].description").value(description))
            .andExpect(jsonPath("$.result[0].created_at").isString());

        int id = jdbc.queryForObject("SELECT id FROM news WHERE name = ?", Integer.class, name);
        mvc.perform(put("/api/news/{id}", id).header("Authorization", token).contentType("application/json")
                .content("""
                    {"name":"Edited news","description":null,"image":""}
                    """))
            .andExpect(status().isOk());
        mvc.perform(get("/api/news/{id}", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.result.name").value("Edited news"))
            .andExpect(jsonPath("$.result.image").value("original.png"));
    }

    @Test
    void preservesTournamentAndResultJsonAndUpdateRules() throws Exception {
        String token = adminToken();
        String email = UUID.randomUUID() + "@example.test";
        jdbc.update("INSERT INTO users (username, email, password) VALUES ('Test organizer', ?, 'fixture')", email);
        int user = jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Integer.class, email);
        String name = "Test tournament " + UUID.randomUUID();

        mvc.perform(post("/api/tournaments").header("Authorization", token).contentType("application/json")
                .content("""
                    {"name":"%s","teams":"4","group_count":2,"id_users":%d}
                    """.formatted(name, user)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.result.id").isNumber())
            .andExpect(jsonPath("$.result.teams").value("4"))
            .andExpect(jsonPath("$.result.approval_status").doesNotHaveJsonPath());

        int tournament = jdbc.queryForObject("SELECT id FROM tournaments WHERE name = ?", Integer.class, name);
        mvc.perform(put("/api/tournaments/{id}", tournament).header("Authorization", token).contentType("application/json")
                .content("""
                    {"teams":0,"group_count":3}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.result.id").value(Integer.toString(tournament)))
            .andExpect(jsonPath("$.result.teams").value(0));
        mvc.perform(get("/api/tournaments/user/{id}", user).header("Authorization", token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.result[0].name").value(name))
            .andExpect(jsonPath("$.result[0].teams").value(4))
            .andExpect(jsonPath("$.result[0].group_count").value(3))
            .andExpect(jsonPath("$.result[0].user_name").value("Test organizer"));

        mvc.perform(post("/api/tournament-results").header("Authorization", token).contentType("application/json")
                .content("""
                    {"tournament_id":%d,"result_info":"Final result","image":"match.png"}
                    """.formatted(tournament)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.result.id").isNumber());
        int result = jdbc.queryForObject("SELECT id FROM tournament_results WHERE tournament_id = ?",
            Integer.class, tournament);
        mvc.perform(put("/api/tournament-results/{id}", result).header("Authorization", token).contentType("application/json")
                .content("""
                    {"image":null}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.result.image").hasJsonPath());
        mvc.perform(get("/api/tournament-results/tournament-results/{userId}", user).header("Authorization", token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.result[0].tournament_id").value(tournament))
            .andExpect(jsonPath("$.result[0].result_info").value("Final result"))
            .andExpect(jsonPath("$.result[0].image").isEmpty())
            .andExpect(jsonPath("$.result[0].tournament_name").value(name));
    }
}
