package com.devlogix;

import com.devlogix.auth.security.JwtService;
import com.devlogix.trash.mapper.TrashMapper;
import com.devlogix.trash.service.TrashPurgeScheduler;
import com.devlogix.trash.service.TrashService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql({"/troubleshooting.sql", "/ai-analysis.sql"})
class TrashIntegrationTests extends AuthTestConfig {
    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;
    @Autowired JdbcTemplate db;
    @Autowired TrashMapper mapper;
    @Autowired ObjectProvider<TrashPurgeScheduler> scheduler;
    String owner;
    String other;

    @BeforeEach
    void setup() {
        db.update("INSERT INTO users(id,email,password,nickname) VALUES (501,'trash@test.example','hash','휴지통'),"
                + "(502,'outsider@test.example','hash','다른 사용자')");
        owner = "Bearer " + jwt.issue(501L);
        other = "Bearer " + jwt.issue(502L);
    }

    @Test
    void hidesAndRestoresTheParentGraphWithoutRestoringAnIndividuallyDeletedChild() throws Exception {
        graph(511, 521, 531);
        troubleshooting(522, 511);
        mvc.perform(delete("/api/troubleshootings/522").header("Authorization", owner)).andExpect(status().isOk());
        mvc.perform(get("/api/trash").header("Authorization", owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].recordType").value("TROUBLESHOOTING"))
                .andExpect(jsonPath("$.data[0].id").value(522))
                .andExpect(jsonPath("$.data[0].expiresAt").isString())
                .andExpect(jsonPath("$.data[0].remainingDays").value(7));
        mvc.perform(delete("/api/errors/511").header("Authorization", owner)).andExpect(status().isOk());
        mvc.perform(get("/api/trash").header("Authorization", owner))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].recordType").value("ERROR"))
                .andExpect(jsonPath("$.data[0].title").value("matching error"))
                .andExpect(jsonPath("$.data[0].linkedTroubleshootings.length()").value(2))
                .andExpect(jsonPath("$.data[0].linkedTroubleshootings[0].id").value(522))
                .andExpect(jsonPath("$.data[0].linkedTroubleshootings[0].individuallyDeleted").value(true))
                .andExpect(jsonPath("$.data[0].linkedTroubleshootings[1].id").value(521))
                .andExpect(jsonPath("$.data[0].linkedTroubleshootings[1].individuallyDeleted").value(false));
        mvc.perform(get("/api/trash").header("Authorization", other)).andExpect(jsonPath("$.data.length()").value(0));
        mvc.perform(post("/api/trash/ERROR/511/restore").header("Authorization", other)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/trash/ERROR/511").header("Authorization", other)).andExpect(status().isNotFound());
        mvc.perform(post("/api/trash/TROUBLESHOOTING/522/restore").header("Authorization", owner))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/trash/TROUBLESHOOTING/521").header("Authorization", owner))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/trash/TROUBLESHOOTING/521/restore").header("Authorization", owner))
                .andExpect(status().isNotFound());
        for (String path : List.of("/api/errors/511", "/api/errors/511/analyses", "/api/errors/511/troubleshootings",
                "/api/troubleshootings/521", "/api/troubleshootings/522", "/api/images/531", "/api/images/532")) {
            mvc.perform(get(path).header("Authorization", owner)).andExpect(status().isNotFound());
        }
        mvc.perform(post("/api/errors/511/analyze").header("Authorization", owner)).andExpect(status().isNotFound());
        mvc.perform(get("/api/errors").param("keyword", "matching").header("Authorization", owner))
                .andExpect(jsonPath("$.data.length()").value(0));
        for (String path : List.of("/api/troubleshootings", "/api/troubleshootings/favorites")) {
            mvc.perform(get(path).header("Authorization", owner)).andExpect(jsonPath("$.data.length()").value(0));
        }
        mvc.perform(get("/api/dashboard").header("Authorization", owner))
                .andExpect(jsonPath("$.data.totalErrors").value(0)).andExpect(jsonPath("$.data.favoriteCount").value(0));

        mvc.perform(post("/api/trash/ERROR/511/restore").header("Authorization", owner)).andExpect(status().isOk());
        for (String path : List.of("/api/errors/511", "/api/errors/511/analyses", "/api/troubleshootings/521",
                "/api/images/531", "/api/images/532")) {
            mvc.perform(get(path).header("Authorization", owner)).andExpect(status().isOk());
        }
        mvc.perform(get("/api/troubleshootings/522").header("Authorization", owner)).andExpect(status().isNotFound());
        mvc.perform(get("/api/trash").header("Authorization", owner)).andExpect(jsonPath("$.data[0].id").value(522));
        mvc.perform(post("/api/trash/TROUBLESHOOTING/522/restore").header("Authorization", owner))
                .andExpect(status().isOk());
        mvc.perform(get("/api/troubleshootings/favorites").header("Authorization", owner))
                .andExpect(jsonPath("$.data.length()").value(2));
        mvc.perform(get("/api/dashboard").header("Authorization", owner))
                .andExpect(jsonPath("$.data.totalErrors").value(1)).andExpect(jsonPath("$.data.favoriteCount").value(2));
    }

    @Test
    void purgesPersistedTimestampsAtSevenDaysAndCascadesEveryDependentTable() throws Exception {
        assertNull(scheduler.getIfAvailable());
        LocalDateTime now = LocalDateTime.of(2026, 12, 23, 12, 0);
        LocalDateTime cutoff = now.minusDays(7);
        ZoneId seoul = ZoneId.of("Asia/Seoul");
        var serviceAfterRestart = new TrashService(mapper, Clock.fixed(now.atZone(seoul).toInstant(), seoul));
        graph(511, 521, 531);
        error(512);
        error(513);
        error(514);
        error(515);
        troubleshooting(523, 515);
        troubleshooting(524, 515);
        db.update("UPDATE error_records SET deleted_at = ? WHERE id IN (511, 514)", cutoff);
        db.update("UPDATE error_records SET deleted_at = ? WHERE id = 512", cutoff.plusSeconds(1));
        db.update("UPDATE error_records SET deleted_at = ? WHERE id = 513", cutoff.minusSeconds(1));
        db.update("UPDATE troubleshootings SET deleted_at = ? WHERE id = 523", cutoff);
        db.update("UPDATE troubleshootings SET deleted_at = ? WHERE id = 524", cutoff.plusSeconds(1));
        mvc.perform(post("/api/trash/ERROR/514/restore").header("Authorization", owner)).andExpect(status().isOk());

        assertEquals(3, serviceAfterRestart.purgeExpired());
        assertEquals(List.of(512L, 514L, 515L), db.queryForList(
                "SELECT id FROM error_records WHERE user_id = 501 ORDER BY id", Long.class));
        assertEquals(List.of(524L), db.queryForList(
                "SELECT id FROM troubleshootings WHERE error_record_id = 515", Long.class));
        assertEquals(0, serviceAfterRestart.purgeExpired());
        assertEquals(0, count("error_details", "error_record_id", 511));
        assertEquals(0, count("ai_analyses", "error_record_id", 511));
        assertEquals(0, count("error_status_history", "error_record_id", 511));
        assertEquals(0, count("troubleshootings", "id", 521));
        assertEquals(0, count("troubleshooting_improvement_analyses", "troubleshooting_id", 521));
        assertEquals(0, count("image_attachments", "user_id", 501));
        mvc.perform(post("/api/trash/ERROR/511/restore").header("Authorization", owner)).andExpect(status().isNotFound());
    }

    private void graph(long errorId, long troubleshootingId, long imageId) {
        error(errorId);
        troubleshooting(troubleshootingId, errorId);
        db.update("INSERT INTO error_details(error_record_id,error_message,sort_order) VALUES (?,'details',0)", errorId);
        db.update("INSERT INTO ai_analyses(error_record_id,root_cause,explanation,solution) VALUES (?,'a','b','c')",
                errorId);
        db.update("INSERT INTO error_status_history(error_record_id,status) VALUES (?,'SOLVED')", errorId);
        db.update("""
                INSERT INTO troubleshooting_improvement_analyses(troubleshooting_id,summary,stability,performance,
                    maintainability,considerations,suggested_effect,model_name,analyzed_at,input_hash,input_snapshot)
                VALUES (?,'a','b','c','d','e','f','test',CURRENT_TIMESTAMP,?,'{}')
                """, troubleshootingId, "0".repeat(64));
        db.update("""
                INSERT INTO image_attachments(id,user_id,error_record_id,troubleshooting_id,
                    file_name,content_type,size_bytes,image_data)
                VALUES (?,501,?,NULL,'error.png','image/png',1,?),(?,501,NULL,?,'fix.png','image/png',1,?)
                """, imageId, errorId, new byte[]{1}, imageId + 1, troubleshootingId, new byte[]{2});
    }

    private void error(long id) {
        db.update("""
                INSERT INTO error_records(id,user_id,title,language,error_message,created_at)
                VALUES (?,501,'matching error','Java','timeout','2026-12-01 00:00:00')
                """, id);
    }

    private void troubleshooting(long id, long errorId) {
        db.update("""
                INSERT INTO troubleshootings(id,error_record_id,title,improvement_reason,is_favorite,created_at)
                VALUES (?,?,'개선 기록','WHY',TRUE,'2026-12-01 00:00:00')
                """, id, errorId);
    }

    private int count(String table, String column, long id) {
        return db.queryForObject("SELECT COUNT(*) FROM " + table + " WHERE " + column + " = ?", Integer.class, id);
    }
}
