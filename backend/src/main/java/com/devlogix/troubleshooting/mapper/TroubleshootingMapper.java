package com.devlogix.troubleshooting.mapper;

import com.devlogix.troubleshooting.domain.Troubleshooting;
import com.devlogix.troubleshooting.dto.TroubleshootingRequest;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

@Mapper
public interface TroubleshootingMapper {
    boolean ownsError(@Param("userId") long userId, @Param("errorId") long errorId);

    int insert(@Param("userId") long userId, @Param("item") Troubleshooting item,
               @Param("body") TroubleshootingRequest body);

    List<Troubleshooting> list(@Param("userId") long userId, @Param("errorId") Long errorId,
                               @Param("favorites") boolean favorites);

    Optional<Troubleshooting> find(@Param("userId") long userId, @Param("id") long id);

    int update(@Param("userId") long userId, @Param("id") long id,
               @Param("body") TroubleshootingRequest body);

    int favorite(@Param("userId") long userId, @Param("id") long id, @Param("state") boolean state);

    int softDelete(
            @Param("userId") long userId,
            @Param("id") long id,
            @Param("deletedAt") LocalDateTime deletedAt);
}
