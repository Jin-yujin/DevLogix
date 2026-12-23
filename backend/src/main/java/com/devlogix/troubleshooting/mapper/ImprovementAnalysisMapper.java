package com.devlogix.troubleshooting.mapper;

import com.devlogix.troubleshooting.domain.TroubleshootingImprovementAnalysis;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Optional;

@Mapper
public interface ImprovementAnalysisMapper {
    @Insert("""
            INSERT INTO troubleshooting_improvement_analyses
                (troubleshooting_id, summary, stability, performance, maintainability,
                 considerations, suggested_effect, model_name, analyzed_at, input_hash, input_snapshot)
            SELECT t.id, #{analysis.summary}, #{analysis.stability}, #{analysis.performance},
                   #{analysis.maintainability}, #{analysis.considerations},
                   #{analysis.suggestedEffect}, #{analysis.modelName}, #{analysis.analyzedAt},
                   #{analysis.inputHash}, #{analysis.inputSnapshot}
            FROM troubleshootings t
            JOIN error_records e ON e.id = t.error_record_id
            WHERE t.id = #{troubleshootingId}
              AND t.deleted_at IS NULL
              AND e.user_id = #{userId}
              AND e.deleted_at IS NULL
            """)
    @Options(useGeneratedKeys = true, keyProperty = "analysis.id", keyColumn = "id")
    int insert(
            @Param("troubleshootingId") long troubleshootingId,
            @Param("userId") long userId,
            @Param("analysis") TroubleshootingImprovementAnalysis analysis);

    @Select("""
            SELECT a.*
            FROM troubleshooting_improvement_analyses a
            JOIN troubleshootings t ON t.id = a.troubleshooting_id
            JOIN error_records e ON e.id = t.error_record_id
            WHERE a.troubleshooting_id = #{troubleshootingId}
              AND t.deleted_at IS NULL
              AND e.user_id = #{userId}
              AND e.deleted_at IS NULL
            ORDER BY a.analyzed_at DESC, a.id DESC
            LIMIT 1
            """)
    Optional<TroubleshootingImprovementAnalysis> findLatest(
            @Param("troubleshootingId") long troubleshootingId,
            @Param("userId") long userId);
}
