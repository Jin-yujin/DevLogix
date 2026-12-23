package com.devlogix.trash.dto;

import java.time.LocalDateTime;
import java.util.List;

public record TrashEntry(
        String recordType,
        long id,
        String title,
        LocalDateTime deletedAt,
        LocalDateTime expiresAt,
        long remainingDays,
        List<LinkedTroubleshooting> linkedTroubleshootings
) {
    public TrashEntry(String recordType, long id, String title, LocalDateTime deletedAt) {
        this(recordType, id, title, deletedAt, null, 0, List.of());
    }

    public record LinkedTroubleshooting(long id, String title, boolean individuallyDeleted,
                                        LocalDateTime deletedAt, LocalDateTime expiresAt, long remainingDays) {}
}
