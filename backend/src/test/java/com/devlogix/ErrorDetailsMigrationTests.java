package com.devlogix;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Transactional
@Sql({"/troubleshooting.sql", "/ai-analysis.sql"})
class ErrorDetailsMigrationTests extends AuthTestConfig {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void migrationBackfillsLegacyFieldsAndCanBeRerun() throws Exception {
        String email = UUID.randomUUID() + "@migration.test";
        jdbcTemplate.update(
                "INSERT INTO users (email, password, nickname) VALUES (?, ?, ?)",
                email, "not-a-real-password", "Migration");
        Long userId = jdbcTemplate.queryForObject(
                "SELECT id FROM users WHERE email = ?", Long.class, email);
        jdbcTemplate.update("""
                INSERT INTO error_records
                    (user_id, title, language, error_message, code_snippet)
                VALUES (?, 'legacy', 'Java', 'legacy message', 'legacy code')
                """, userId);
        Long errorId = jdbcTemplate.queryForObject(
                "SELECT id FROM error_records WHERE user_id = ?", Long.class, userId);

        String script = Files.readString(migrationPath(), StandardCharsets.UTF_8)
                .replaceFirst("(?i)USE\\s+devlogix\\s*;", "");
        var resource = new ByteArrayResource(script.getBytes(StandardCharsets.UTF_8));
        jdbcTemplate.execute((ConnectionCallback<Void>) connection -> {
            ScriptUtils.executeSqlScript(connection, resource);
            ScriptUtils.executeSqlScript(connection, resource);
            return null;
        });

        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM error_details WHERE error_record_id = ?",
                Integer.class, errorId));
        assertEquals("legacy message", jdbcTemplate.queryForObject(
                "SELECT error_message FROM error_details WHERE error_record_id = ? AND sort_order = 0",
                String.class, errorId));
        assertEquals("legacy code", jdbcTemplate.queryForObject(
                "SELECT code_snippet FROM error_details WHERE error_record_id = ? AND sort_order = 0",
                String.class, errorId));
    }

    private Path migrationPath() {
        Path fromBackend = Path.of("..", "database", "migrations", "V2__error_details.sql");
        if (Files.exists(fromBackend)) return fromBackend;
        return Path.of("database", "migrations", "V2__error_details.sql");
    }
}
