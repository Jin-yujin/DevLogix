package com.devlogix.attachment.mapper;

import com.devlogix.attachment.dto.ImageAttachment;
import com.devlogix.attachment.dto.ImageContent;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Delete;

import java.util.List;

@Mapper
public interface ImageAttachmentMapper {

    @Insert("""
            INSERT INTO image_attachments
                (user_id, error_record_id, troubleshooting_id, file_name, content_type,
                 size_bytes, sort_order, image_data)
            VALUES
                (#{userId}, #{errorRecordId}, #{troubleshootingId}, #{fileName}, #{contentType},
                 #{sizeBytes}, #{sortOrder}, #{imageData})
            """)
    int insert(ImageContent image);

    @Select("""
            <script>
            SELECT id, error_record_id, troubleshooting_id, file_name, content_type,
                   size_bytes, sort_order, created_at
            FROM image_attachments
            WHERE user_id = #{userId}
              AND error_record_id IN
              <foreach collection="recordIds" item="recordId" open="(" separator="," close=")">
                  #{recordId}
              </foreach>
            ORDER BY error_record_id, sort_order, id
            </script>
            """)
    List<ImageAttachment> listForErrors(
            @Param("userId") long userId,
            @Param("recordIds") List<Long> recordIds);

    @Select("""
            <script>
            SELECT id, error_record_id, troubleshooting_id, file_name, content_type,
                   size_bytes, sort_order, created_at
            FROM image_attachments
            WHERE user_id = #{userId}
              AND troubleshooting_id IN
              <foreach collection="recordIds" item="recordId" open="(" separator="," close=")">
                  #{recordId}
              </foreach>
            ORDER BY troubleshooting_id, sort_order, id
            </script>
            """)
    List<ImageAttachment> listForTroubleshootings(
            @Param("userId") long userId,
            @Param("recordIds") List<Long> recordIds);

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM image_attachments
            WHERE user_id = #{userId}
              AND error_record_id = #{recordId}
              AND id IN
              <foreach collection="imageIds" item="imageId" open="(" separator="," close=")">
                  #{imageId}
              </foreach>
            </script>
            """)
    int countKeptErrorImages(
            @Param("userId") long userId,
            @Param("recordId") long recordId,
            @Param("imageIds") List<Long> imageIds);

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM image_attachments
            WHERE user_id = #{userId}
              AND troubleshooting_id = #{recordId}
              AND id IN
              <foreach collection="imageIds" item="imageId" open="(" separator="," close=")">
                  #{imageId}
              </foreach>
            </script>
            """)
    int countKeptTroubleshootingImages(
            @Param("userId") long userId,
            @Param("recordId") long recordId,
            @Param("imageIds") List<Long> imageIds);

    @Delete("""
            <script>
            DELETE FROM image_attachments
            WHERE user_id = #{userId} AND error_record_id = #{recordId}
            <if test="imageIds != null and !imageIds.isEmpty()">
                AND id NOT IN
                <foreach collection="imageIds" item="imageId" open="(" separator="," close=")">
                    #{imageId}
                </foreach>
            </if>
            </script>
            """)
    int deleteUnkeptErrorImages(
            @Param("userId") long userId,
            @Param("recordId") long recordId,
            @Param("imageIds") List<Long> imageIds);

    @Delete("""
            <script>
            DELETE FROM image_attachments
            WHERE user_id = #{userId} AND troubleshooting_id = #{recordId}
            <if test="imageIds != null and !imageIds.isEmpty()">
                AND id NOT IN
                <foreach collection="imageIds" item="imageId" open="(" separator="," close=")">
                    #{imageId}
                </foreach>
            </if>
            </script>
            """)
    int deleteUnkeptTroubleshootingImages(
            @Param("userId") long userId,
            @Param("recordId") long recordId,
            @Param("imageIds") List<Long> imageIds);

    @Update("""
            UPDATE image_attachments
            SET sort_order = #{sortOrder}
            WHERE id = #{imageId} AND user_id = #{userId} AND error_record_id = #{recordId}
            """)
    int orderErrorImage(
            @Param("userId") long userId,
            @Param("recordId") long recordId,
            @Param("imageId") long imageId,
            @Param("sortOrder") int sortOrder);

    @Update("""
            UPDATE image_attachments
            SET sort_order = #{sortOrder}
            WHERE id = #{imageId} AND user_id = #{userId} AND troubleshooting_id = #{recordId}
            """)
    int orderTroubleshootingImage(
            @Param("userId") long userId,
            @Param("recordId") long recordId,
            @Param("imageId") long imageId,
            @Param("sortOrder") int sortOrder);

    @Select("""
            SELECT i.id, i.user_id, i.error_record_id, i.troubleshooting_id, i.file_name,
                   i.content_type, i.size_bytes, i.sort_order, i.image_data
            FROM image_attachments i
            LEFT JOIN troubleshootings t ON t.id = i.troubleshooting_id
            LEFT JOIN error_records e ON e.id = COALESCE(i.error_record_id, t.error_record_id)
            WHERE i.id = #{imageId}
              AND i.user_id = #{userId}
              AND e.user_id = #{userId}
              AND e.deleted_at IS NULL
              AND (i.troubleshooting_id IS NULL OR t.deleted_at IS NULL)
            """)
    ImageContent findContentForUser(
            @Param("imageId") long imageId,
            @Param("userId") long userId);
}
