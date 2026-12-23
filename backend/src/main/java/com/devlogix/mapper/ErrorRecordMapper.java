
package com.devlogix.mapper;

import com.devlogix.dto.ErrorRecord;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface ErrorRecordMapper {

    // 1. 에러 등록
    @Insert("""
        INSERT INTO error_records
        (user_id, title, language, framework, error_message, code_snippet, other_memo)
        VALUES
        (#{userId}, #{title}, #{language}, #{framework}, #{errorMessage}, #{codeSnippet}, #{otherMemo})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(ErrorRecord errorRecord);

    // 2. 에러 목록 조회, 검색 및 필터링
    @Select("""
        <script>
        SELECT e.*
        FROM error_records e
        WHERE e.user_id = #{userId}
          AND e.deleted_at IS NULL

        <if test="keyword != null and keyword != ''">
            AND (
                LOWER(e.title) LIKE CONCAT('%', LOWER(#{keyword}), '%')
                OR LOWER(e.language) LIKE CONCAT('%', LOWER(#{keyword}), '%')
                OR LOWER(e.framework) LIKE CONCAT('%', LOWER(#{keyword}), '%')
                OR LOWER(e.error_message) LIKE CONCAT('%', LOWER(#{keyword}), '%')
                OR EXISTS (
                    SELECT 1
                    FROM error_details d
                    WHERE d.error_record_id = e.id
                      AND (
                        LOWER(d.error_message) LIKE CONCAT('%', LOWER(#{keyword}), '%')
                        OR LOWER(d.file_path) LIKE CONCAT('%', LOWER(#{keyword}), '%')
                      )
                )
            )
        </if>

        <choose>
            <when test="languageExact != null and languageExact != ''">
                AND e.language = #{languageExact}
            </when>
            <when test="language != null and language != ''">
                AND LOWER(e.language) LIKE CONCAT('%', LOWER(#{language}), '%')
            </when>
        </choose>

        <if test="status != null and status != ''">
            AND e.status = #{status}
        </if>

        ORDER BY e.created_at DESC, e.id DESC
        </script>
        """)
    List<ErrorRecord> findAll(
            @Param("userId") Long userId,
            @Param("keyword") String keyword,
            @Param("language") String language,
            @Param("status") String status,
            @Param("languageExact") String languageExact
    );

    // 3. 에러 상세 조회
    @Select("""
        SELECT *
        FROM error_records
        WHERE id = #{id}
        AND user_id = #{userId}
        AND deleted_at IS NULL
        """)
    ErrorRecord findById(
            @Param("id") Long id,
            @Param("userId") Long userId
    );

    // 4. 에러 수정
    @Update("""
        UPDATE error_records
        SET title = #{title},
            language = #{language},
            framework = #{framework},
            error_message = #{errorMessage},
            code_snippet = #{codeSnippet},
            other_memo = #{otherMemo}
        WHERE id = #{id}
        AND user_id = #{userId}
        AND deleted_at IS NULL
        """)
    int update(ErrorRecord errorRecord);

    // 5. 에러 삭제
    @Update("""
        UPDATE error_records
        SET deleted_at = #{deletedAt}
        WHERE id = #{id}
        AND user_id = #{userId}
        AND deleted_at IS NULL
        """)
    int softDelete(
            @Param("id") Long id,
            @Param("userId") Long userId,
            @Param("deletedAt") java.time.LocalDateTime deletedAt
    );

    // 6. 해결 상태 변경
    @Update("""
        UPDATE error_records
        SET status = #{status}
        WHERE id = #{id}
        AND user_id = #{userId}
        AND deleted_at IS NULL
        """)
    int updateStatus(
            @Param("id") Long id,
            @Param("userId") Long userId,
            @Param("status") String status
    );

    @Select("""
        SELECT status
        FROM error_records
        WHERE id = #{id} AND user_id = #{userId} AND deleted_at IS NULL
        FOR UPDATE
        """)
    String findStatusForUpdate(@Param("id") Long id, @Param("userId") Long userId);

    @Insert("""
        INSERT INTO error_status_history (error_record_id, status, changed_at)
        SELECT id, #{status}, #{changedAt}
        FROM error_records
        WHERE id = #{id} AND user_id = #{userId} AND deleted_at IS NULL
        """)
    int insertStatusHistory(
            @Param("id") Long id,
            @Param("userId") Long userId,
            @Param("status") String status,
            @Param("changedAt") java.time.LocalDateTime changedAt
    );
}
