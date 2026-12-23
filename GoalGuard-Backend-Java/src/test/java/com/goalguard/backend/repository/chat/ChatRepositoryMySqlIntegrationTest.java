package com.goalguard.backend.repository.chat;

import com.goalguard.backend.projection.chat.ChatProfileProjection;
import static org.assertj.core.api.Assertions.assertThat;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
@EnabledIfEnvironmentVariable(named = "GOALGUARD_INTEGRATION_DB_URL", matches = ".+")
class ChatRepositoryMySqlIntegrationTest {
    @Autowired
    private ChatRepository chat;

    @Autowired
    private JdbcTemplate jdbc;

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", () -> System.getenv("GOALGUARD_INTEGRATION_DB_URL"));
        properties.add("GOALGUARD_JWT_SECRET", () -> "goalguard-local-test-secret");
    }

    @Test
    void readsProfileAndRoleFromSharedUserMapping() {
        long adminId = insertUser("isAdmin");
        long clientId = insertUser("isClient");

        assertThat(chat.profile(adminId)).contains(new ChatProfileProjection("Test player", 30, "other"));
        assertThat(chat.isAdministrator(adminId)).isTrue();
        assertThat(chat.isAdministrator(clientId)).isFalse();
        assertThat(chat.profile(Long.MAX_VALUE)).isEmpty();
        assertThat(chat.isAdministrator(Long.MAX_VALUE)).isFalse();
    }

    private long insertUser(String role) {
        String email = UUID.randomUUID() + "@example.test";
        jdbc.update("""
            INSERT INTO users (email, username, password, age, gender, role)
            VALUES (?, 'Test player', 'fixture', 30, 'other', ?)
            """, email, role);
        return jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, email);
    }
}
