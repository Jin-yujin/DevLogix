package com.devlogix.growth.mapper;

import com.devlogix.growth.domain.WeeklyGrowthReport;
import com.devlogix.growth.dto.GrowthErrorEvidence;
import com.devlogix.growth.dto.GrowthTroubleshootingEvidence;
import com.devlogix.growth.dto.WeeklyGrowthStats.TechnologyCount;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.cursor.Cursor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface WeeklyGrowthMapper {
    String ACTIVE_ERROR = " e.user_id = #{userId} AND e.deleted_at IS NULL ";
    String ACTIVE_TROUBLESHOOTING = ACTIVE_ERROR + " AND t.deleted_at IS NULL ";
    String NEW_ERRORS = ACTIVE_ERROR + " AND e.created_at >= #{start} AND e.created_at < #{end} ";
    String NEW_TROUBLESHOOTINGS = ACTIVE_TROUBLESHOOTING + " AND t.created_at >= #{start} AND t.created_at < #{end} ";

    record ErrorCounts(long total, long solved) {}
    record TroubleshootingCounts(long total, long why) {}

    @Select("SELECT COUNT(*), COUNT(CASE WHEN e.status = 'SOLVED' THEN 1 END) FROM error_records e WHERE " + NEW_ERRORS)
    ErrorCounts newErrors(long userId, LocalDateTime start, LocalDateTime end);

    @Select("""
            SELECT COUNT(DISTINCT h.error_record_id)
            FROM error_status_history h JOIN error_records e ON e.id = h.error_record_id
            WHERE h.status = 'SOLVED' AND h.changed_at >= #{start} AND h.changed_at < #{end} AND
            """ + ACTIVE_ERROR)
    long solvedDuringWeek(long userId, LocalDateTime start, LocalDateTime end);

    @Select("""
            SELECT COUNT(*), COUNT(CASE WHEN TRIM(t.improvement_reason) <> '' THEN 1 END)
            FROM troubleshootings t JOIN error_records e ON e.id = t.error_record_id WHERE
            """ + NEW_TROUBLESHOOTINGS)
    TroubleshootingCounts newTroubleshootings(long userId, LocalDateTime start, LocalDateTime end);

    @Select("""
            SELECT COUNT(*) FROM ai_analyses a JOIN error_records e ON e.id = a.error_record_id
            WHERE a.created_at >= #{start} AND a.created_at < #{end} AND
            """ + ACTIVE_ERROR)
    long errorAnalyses(long userId, LocalDateTime start, LocalDateTime end);

    @Select("""
            SELECT COUNT(*) FROM troubleshooting_improvement_analyses a
            JOIN troubleshootings t ON t.id = a.troubleshooting_id
            JOIN error_records e ON e.id = t.error_record_id
            WHERE a.analyzed_at >= #{start} AND a.analyzed_at < #{end} AND
            """ + ACTIVE_TROUBLESHOOTING)
    long improvementAnalyses(long userId, LocalDateTime start, LocalDateTime end);

    @Select("SELECT e.language, COUNT(*) FROM error_records e WHERE " + NEW_ERRORS
            + " AND TRIM(e.language) <> '' GROUP BY e.language ORDER BY COUNT(*) DESC, e.language")
    List<TechnologyCount> languages(long userId, LocalDateTime start, LocalDateTime end);

    @Select("SELECT e.framework, COUNT(*) FROM error_records e WHERE " + NEW_ERRORS
            + " AND TRIM(e.framework) <> '' GROUP BY e.framework ORDER BY COUNT(*) DESC, e.framework")
    List<TechnologyCount> frameworks(long userId, LocalDateTime start, LocalDateTime end);

    @Select("""
            SELECT e.id, e.title, e.language, e.framework, e.status, e.created_at, e.updated_at
            FROM error_records e WHERE
            """ + ACTIVE_ERROR + """
              AND ((e.created_at >= #{start} AND e.created_at < #{end}) OR EXISTS (
                SELECT 1 FROM error_status_history h WHERE h.error_record_id = e.id AND h.status = 'SOLVED'
                  AND h.changed_at >= #{start} AND h.changed_at < #{end}))
            ORDER BY e.created_at DESC, e.id DESC LIMIT 12
            """)
    List<GrowthErrorEvidence> errorEvidence(long userId, LocalDateTime start, LocalDateTime end);

    @Select("""
            SELECT t.id, t.error_record_id, t.title, e.title AS error_title, e.language, e.framework,
                   t.resolution_note, t.improvement_reason, t.improvement_effect, t.created_at, t.updated_at
            FROM troubleshootings t JOIN error_records e ON e.id = t.error_record_id WHERE
            """ + NEW_TROUBLESHOOTINGS + " ORDER BY t.created_at DESC, t.id DESC LIMIT 12")
    List<GrowthTroubleshootingEvidence> troubleshootingEvidence(long userId, LocalDateTime start, LocalDateTime end);

    @Select("""
            SELECT CONCAT('error:', e.id, ':', e.updated_at) AS record_version FROM error_records e WHERE
            """ + ACTIVE_ERROR + """
            AND ((e.created_at >= #{start} AND e.created_at < #{end})
              OR EXISTS (SELECT 1 FROM error_status_history h WHERE h.error_record_id = e.id AND h.status = 'SOLVED'
                         AND h.changed_at >= #{start} AND h.changed_at < #{end})
              OR EXISTS (SELECT 1 FROM ai_analyses a WHERE a.error_record_id = e.id
                         AND a.created_at >= #{start} AND a.created_at < #{end}))
            UNION ALL
            SELECT CONCAT('troubleshooting:', t.id, ':', t.updated_at, ':', e.updated_at) AS record_version
            FROM troubleshootings t JOIN error_records e ON e.id = t.error_record_id WHERE
            """ + ACTIVE_TROUBLESHOOTING + """
            AND ((t.created_at >= #{start} AND t.created_at < #{end})
              OR EXISTS (SELECT 1 FROM troubleshooting_improvement_analyses a WHERE a.troubleshooting_id = t.id
                         AND a.analyzed_at >= #{start} AND a.analyzed_at < #{end}))
            ORDER BY record_version
            """)
    Cursor<String> recordVersions(long userId, LocalDateTime start, LocalDateTime end);

    @Select("""
            SELECT t.title FROM troubleshootings t JOIN error_records e ON e.id = t.error_record_id
            WHERE t.id = #{id} AND
            """ + ACTIVE_TROUBLESHOOTING)
    String activeCandidateTitle(long userId, long id);

    @Select("SELECT * FROM weekly_growth_reports WHERE user_id = #{userId} AND week_start = #{weekStart}")
    WeeklyGrowthReport find(long userId, LocalDate weekStart);

    @Select("SELECT id FROM users WHERE id = #{userId} FOR UPDATE")
    Long lockOwner(long userId);

    @Insert("""
            INSERT INTO weekly_growth_reports
                (user_id, week_start, week_end, statistics_snapshot, report_content,
                 evidence_snapshot, evidence_hash, model_name, generated_at)
            VALUES (#{userId}, #{weekStart}, #{weekEnd}, #{statisticsSnapshot}, #{reportContent},
                    #{evidenceSnapshot}, #{evidenceHash}, #{modelName}, #{generatedAt})
            """)
    int insert(WeeklyGrowthReport report);

    @Update("""
            UPDATE weekly_growth_reports
            SET statistics_snapshot = #{report.statisticsSnapshot}, report_content = #{report.reportContent},
                evidence_snapshot = #{report.evidenceSnapshot}, evidence_hash = #{report.evidenceHash},
                model_name = #{report.modelName}, generated_at = #{report.generatedAt}
            WHERE user_id = #{report.userId} AND week_start = #{report.weekStart}
            """)
    int update(@Param("report") WeeklyGrowthReport report);
}
