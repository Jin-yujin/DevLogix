package com.devlogix.trash.mapper;

import com.devlogix.trash.dto.TrashEntry;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Arg;
import org.apache.ibatis.annotations.ConstructorArgs;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface TrashMapper {
    record LinkedRow(long parentId, long id, String title, LocalDateTime deletedAt) {}

    @Select("""
            SELECT e.id AS parent_id, t.id, t.title, t.deleted_at
            FROM error_records e JOIN troubleshootings t ON t.error_record_id = e.id
            WHERE e.user_id = #{userId} AND e.deleted_at IS NOT NULL
            ORDER BY t.created_at DESC, t.id DESC
            """)
    List<LinkedRow> listLinkedToDeletedErrors(@Param("userId") long userId);

    @ConstructorArgs({
            @Arg(column = "record_type", javaType = String.class),
            @Arg(column = "id", javaType = long.class),
            @Arg(column = "title", javaType = String.class),
            @Arg(column = "deleted_at", javaType = LocalDateTime.class)
    })
    @Select("""
            SELECT 'ERROR' AS record_type, id, title, deleted_at
            FROM error_records
            WHERE user_id = #{userId} AND deleted_at IS NOT NULL
            """)
    List<TrashEntry> listDeletedErrors(@Param("userId") long userId);

    @ConstructorArgs({
            @Arg(column = "record_type", javaType = String.class),
            @Arg(column = "id", javaType = long.class),
            @Arg(column = "title", javaType = String.class),
            @Arg(column = "deleted_at", javaType = LocalDateTime.class)
    })
    @Select("""
            SELECT 'TROUBLESHOOTING' AS record_type, t.id, t.title, t.deleted_at
            FROM troubleshootings t
            JOIN error_records e ON e.id = t.error_record_id
            WHERE e.user_id = #{userId}
              AND e.deleted_at IS NULL
              AND t.deleted_at IS NOT NULL
            """)
    List<TrashEntry> listDeletedTroubleshootings(@Param("userId") long userId);

    @Update("""
            UPDATE error_records
            SET deleted_at = NULL
            WHERE id = #{id} AND user_id = #{userId} AND deleted_at IS NOT NULL
            """)
    int restoreError(@Param("id") long id, @Param("userId") long userId);

    @Select("""
            SELECT id
            FROM error_records
            WHERE user_id = #{userId} AND deleted_at IS NULL
              AND id = (SELECT error_record_id FROM troubleshootings WHERE id = #{id})
            FOR UPDATE
            """)
    Long lockActiveParent(@Param("id") long id, @Param("userId") long userId);

    @Update("""
            UPDATE troubleshootings
            SET deleted_at = NULL
            WHERE id = #{id}
              AND deleted_at IS NOT NULL
              AND EXISTS (
                  SELECT 1 FROM error_records e
                  WHERE e.id = troubleshootings.error_record_id
                    AND e.user_id = #{userId}
                    AND e.deleted_at IS NULL
              )
            """)
    int restoreTroubleshooting(@Param("id") long id, @Param("userId") long userId);

    @Delete("""
            DELETE FROM error_records
            WHERE id = #{id} AND user_id = #{userId} AND deleted_at IS NOT NULL
            """)
    int permanentlyDeleteError(@Param("id") long id, @Param("userId") long userId);

    @Delete("""
            DELETE FROM troubleshootings
            WHERE id = #{id}
              AND deleted_at IS NOT NULL
              AND error_record_id IN (
                  SELECT id FROM error_records
                  WHERE user_id = #{userId} AND deleted_at IS NULL
              )
            """)
    int permanentlyDeleteTroubleshooting(@Param("id") long id, @Param("userId") long userId);

    @Delete("""
            DELETE FROM troubleshootings
            WHERE deleted_at IS NOT NULL AND deleted_at <= #{cutoff}
            """)
    int purgeExpiredTroubleshootings(@Param("cutoff") LocalDateTime cutoff);

    @Delete("""
            DELETE FROM error_records
            WHERE deleted_at IS NOT NULL AND deleted_at <= #{cutoff}
            """)
    int purgeExpiredErrors(@Param("cutoff") LocalDateTime cutoff);
}
