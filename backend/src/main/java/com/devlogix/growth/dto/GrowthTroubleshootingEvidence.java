package com.devlogix.growth.dto;

import java.time.LocalDateTime;

public record GrowthTroubleshootingEvidence(
        long id,
        long errorRecordId,
        String title,
        String errorTitle,
        String language,
        String framework,
        String resolutionNote,
        String improvementReason,
        String improvementEffect,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
