package com.devlogix.mapper;

import com.devlogix.dto.ErrorDetail;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ErrorDetailMapper {

    @Insert("""
            <script>
            INSERT INTO error_details
                (error_record_id, file_path, error_message, code_snippet, sort_order)
            VALUES
            <foreach collection="details" item="detail" separator=",">
                (#{errorRecordId}, #{detail.filePath}, #{detail.errorMessage},
                 #{detail.codeSnippet}, #{detail.sortOrder})
            </foreach>
            </script>
            """)
    int insertAll(
            @Param("errorRecordId") Long errorRecordId,
            @Param("details") List<ErrorDetail> details
    );

    @Delete("""
            DELETE FROM error_details
            WHERE error_record_id = #{errorRecordId}
            """)
    int deleteByErrorRecordId(@Param("errorRecordId") Long errorRecordId);

    @Select("""
            SELECT id, error_record_id, file_path, error_message, code_snippet, sort_order
            FROM error_details
            WHERE error_record_id = #{errorRecordId}
            ORDER BY sort_order ASC, id ASC
            """)
    List<ErrorDetail> findByErrorRecordId(@Param("errorRecordId") Long errorRecordId);

    @Select("""
            <script>
            SELECT id, error_record_id, file_path, error_message, code_snippet, sort_order
            FROM error_details
            WHERE error_record_id IN
            <foreach collection="errorRecordIds" item="id" open="(" separator="," close=")">
                #{id}
            </foreach>
            ORDER BY error_record_id ASC, sort_order ASC, id ASC
            </script>
            """)
    List<ErrorDetail> findByErrorRecordIds(@Param("errorRecordIds") List<Long> errorRecordIds);
}
