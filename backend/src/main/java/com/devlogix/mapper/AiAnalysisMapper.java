package com.devlogix.mapper;

import com.devlogix.dto.AiAnalysis;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface AiAnalysisMapper {

    // 1. AI 분석 결과 저장
    @Insert("""
            INSERT INTO ai_analyses (
                error_record_id,
                root_cause,
                explanation,
                solution,
                suggested_code,
                model_name
            )
            SELECT id, #{analysis.rootCause}, #{analysis.explanation}, #{analysis.solution},
                   #{analysis.suggestedCode}, #{analysis.modelName}
            FROM error_records
            WHERE id = #{analysis.errorRecordId} AND user_id = #{userId} AND deleted_at IS NULL
            """)
    @Options(useGeneratedKeys = true, keyProperty = "analysis.id", keyColumn = "id")
    int insert(@Param("analysis") AiAnalysis analysis, @Param("userId") Long userId);


    // 2. 특정 AI 분석 결과 조회
    @Select("""
            SELECT a.*
            FROM ai_analyses a
            JOIN error_records e
                ON a.error_record_id = e.id
            WHERE a.id = #{id}
              AND e.user_id = #{userId}
              AND e.deleted_at IS NULL
            """)
    AiAnalysis findById(
            @Param("id") Long id,
            @Param("userId") Long userId
    );


    // 3. 특정 에러의 AI 분석 이력 조회
    @Select("""
            SELECT a.*
            FROM ai_analyses a
            JOIN error_records e
                ON a.error_record_id = e.id
            WHERE a.error_record_id = #{errorRecordId}
              AND e.user_id = #{userId}
              AND e.deleted_at IS NULL
            ORDER BY a.created_at DESC, a.id DESC
            """)
    List<AiAnalysis> findAllByErrorRecordId(
            @Param("errorRecordId") Long errorRecordId,
            @Param("userId") Long userId
    );
}
