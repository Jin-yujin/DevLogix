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
            WHERE user_id = #{userId}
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
            """)
    DashboardResponse.TroubleshootingCounts countTroubleshootings(
            @Param("userId") Long userId
    );


    // 3. 프로그래밍 언어별 에러 발생 건수
    @Select("""
            SELECT
                language,
                COUNT(*) AS count
            FROM error_records
            WHERE user_id = #{userId}
            GROUP BY language
            ORDER BY COUNT(*) DESC, language ASC
            """)
    List<DashboardResponse.LanguageCount> countByLanguage(
            @Param("userId") Long userId
    );


    // 4. 기간별 에러 발생 건수
    @Select("""
            SELECT
                CAST(created_at AS DATE) AS date,
                COUNT(*) AS count
            FROM error_records
            WHERE user_id = #{userId}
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
}