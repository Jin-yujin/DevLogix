package com.devlogix.mapper;

import com.devlogix.dto.DashboardResponse;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface DashboardMapper {

    // 1. 전체 에러 수 및 해결 상태별 건수
    @Select("""
            SELECT
                COUNT(*) AS total_errors,
                COUNT(CASE WHEN status = 'SOLVED'
                      THEN 1 END) AS solved_errors,
                COUNT(CASE WHEN status = 'UNSOLVED'
                      THEN 1 END) AS unsolved_errors
            FROM error_records
            WHERE user_id = #{userId} AND deleted_at IS NULL
            """)
    DashboardResponse.ErrorCounts countErrors(
            @Param("userId") Long userId
    );


    // 2. 전체 트러블슈팅 및 즐겨찾기 건수
    @Select("""
            SELECT
                COUNT(*) AS total_troubleshootings,
                COUNT(CASE WHEN t.is_favorite = TRUE
                      THEN 1 END) AS favorite_count
            FROM troubleshootings t
            JOIN error_records e
                ON t.error_record_id = e.id
            WHERE e.user_id = #{userId}
              AND e.deleted_at IS NULL
              AND t.deleted_at IS NULL
            """)
    DashboardResponse.TroubleshootingCounts countTroubleshootings(
            @Param("userId") Long userId
    );

    @Select("""
            SELECT COUNT(*) AS total_errors,
                   COUNT(DISTINCT CASE WHEN EXISTS (
                       SELECT 1 FROM troubleshootings t
                       WHERE t.error_record_id = e.id AND t.deleted_at IS NULL
                   ) THEN e.id END) AS errors_with_troubleshooting,
                   COUNT(DISTINCT CASE WHEN EXISTS (
                       SELECT 1 FROM ai_analyses a WHERE a.error_record_id = e.id
                   ) THEN e.id END) AS errors_with_ai_analysis,
                   COUNT(DISTINCT CASE WHEN e.status = 'SOLVED' AND NOT EXISTS (
                       SELECT 1 FROM troubleshootings t
                       WHERE t.error_record_id = e.id AND t.deleted_at IS NULL
                   ) THEN e.id END) AS solved_without_troubleshooting,
                   COUNT(DISTINCT CASE WHEN EXISTS (
                       SELECT 1 FROM ai_analyses a WHERE a.error_record_id = e.id
                   ) AND NOT EXISTS (
                       SELECT 1 FROM troubleshootings t
                       WHERE t.error_record_id = e.id AND t.deleted_at IS NULL
                   ) THEN e.id END) AS ai_without_troubleshooting
            FROM error_records e
            WHERE e.user_id = #{userId} AND e.deleted_at IS NULL
            """)
    DashboardResponse.KnowledgeCounts countKnowledge(@Param("userId") Long userId);


    // 3. 프로그래밍 언어별 에러 발생 건수
    @Select("""
            SELECT language, COUNT(*) AS count,
                   COUNT(CASE WHEN status = 'SOLVED' THEN 1 END) AS solved_count,
                   COUNT(CASE WHEN status = 'UNSOLVED' THEN 1 END) AS unsolved_count
            FROM error_records
            WHERE user_id = #{userId} AND deleted_at IS NULL
            GROUP BY language
            ORDER BY COUNT(*) DESC, language ASC
            """)
    List<DashboardResponse.LanguageCounts> countLanguageStatus(@Param("userId") Long userId);

    @Select("""
            SELECT framework, COUNT(*) AS count
            FROM error_records
            WHERE user_id = #{userId} AND deleted_at IS NULL
              AND framework IS NOT NULL AND TRIM(framework) <> ''
            GROUP BY framework
            ORDER BY COUNT(*) DESC, framework ASC
            LIMIT 10
            """)
    List<DashboardResponse.FrameworkCount> countByFramework(@Param("userId") Long userId);


    // 4. 기간별 에러 발생 건수
    @Select("""
            SELECT
                CAST(created_at AS DATE) AS date,
                COUNT(*) AS count
            FROM error_records
            WHERE user_id = #{userId}
              AND deleted_at IS NULL
              AND created_at >= #{startDate}
              AND created_at < #{endDate}
            GROUP BY CAST(created_at AS DATE)
            ORDER BY CAST(created_at AS DATE) ASC
            """)
    List<DashboardResponse.DailyCount> countByDate(
            @Param("userId") Long userId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    @Select("""
            SELECT CAST(t.created_at AS DATE) AS date, COUNT(*) AS count
            FROM troubleshootings t
            JOIN error_records e ON e.id = t.error_record_id
            WHERE e.user_id = #{userId}
              AND e.deleted_at IS NULL
              AND t.deleted_at IS NULL
              AND t.created_at >= #{startDate}
              AND t.created_at < #{endDate}
            GROUP BY CAST(t.created_at AS DATE)
            ORDER BY CAST(t.created_at AS DATE) ASC
            """)
    List<DashboardResponse.DailyCount> countTroubleshootingsByDate(
            @Param("userId") Long userId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    @Select("""
            SELECT COUNT(*) FROM error_records
            WHERE user_id = #{userId} AND deleted_at IS NULL
              AND created_at >= #{startDate} AND created_at < #{endDate}
            """)
    long countErrorsByRange(
            @Param("userId") Long userId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    @Select("""
            SELECT COUNT(*)
            FROM troubleshootings t JOIN error_records e ON e.id = t.error_record_id
            WHERE e.user_id = #{userId} AND e.deleted_at IS NULL AND t.deleted_at IS NULL
              AND t.created_at >= #{startDate} AND t.created_at < #{endDate}
            """)
    long countTroubleshootingsByRange(
            @Param("userId") Long userId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    @Select("""
            SELECT id, title, language, created_at, 0 AS age_days
            FROM error_records
            WHERE user_id = #{userId} AND deleted_at IS NULL AND status = 'UNSOLVED'
            ORDER BY created_at ASC, id ASC
            LIMIT 5
            """)
    List<DashboardResponse.UnresolvedError> oldestUnresolved(@Param("userId") Long userId);

    @Select("""
            SELECT id, title, language, created_at, 0 AS age_days
            FROM error_records
            WHERE user_id = #{userId} AND deleted_at IS NULL AND status = 'UNSOLVED'
            ORDER BY created_at DESC, id DESC
            LIMIT 5
            """)
    List<DashboardResponse.UnresolvedError> recentUnresolved(@Param("userId") Long userId);

    @Select("""
            SELECT id, title, language, status, created_at
            FROM error_records
            WHERE user_id = #{userId} AND deleted_at IS NULL
            ORDER BY created_at DESC, id DESC
            LIMIT 5
            """)
    List<DashboardResponse.RecentError> recentErrors(@Param("userId") Long userId);

    @Select("""
            SELECT t.id, t.title, t.error_record_id, e.title AS error_title, t.created_at
            FROM troubleshootings t
            JOIN error_records e ON e.id = t.error_record_id
            WHERE e.user_id = #{userId}
              AND e.deleted_at IS NULL
              AND t.deleted_at IS NULL
            ORDER BY t.created_at DESC, t.id DESC
            LIMIT 5
            """)
    List<DashboardResponse.RecentTroubleshooting> recentTroubleshootings(@Param("userId") Long userId);

    @Select("""
            SELECT a.id, a.error_record_id, e.title AS error_title, a.created_at
            FROM ai_analyses a
            JOIN error_records e ON e.id = a.error_record_id
            WHERE e.user_id = #{userId} AND e.deleted_at IS NULL
            ORDER BY a.created_at DESC, a.id DESC
            LIMIT 5
            """)
    List<DashboardResponse.RecentAiAnalysis> recentAiAnalyses(@Param("userId") Long userId);

    @Select("""
            SELECT t.id, t.title, t.error_record_id, e.title AS error_title
            FROM troubleshootings t
            JOIN error_records e ON e.id = t.error_record_id
            WHERE e.user_id = #{userId} AND e.deleted_at IS NULL
              AND t.deleted_at IS NULL AND t.is_favorite = TRUE
            ORDER BY t.updated_at DESC, t.id DESC
            LIMIT 5
            """)
    List<DashboardResponse.FavoriteLink> favoriteTroubleshootings(@Param("userId") Long userId);
}