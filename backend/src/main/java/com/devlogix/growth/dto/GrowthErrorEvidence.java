package com.devlogix.growth.dto;

import java.time.LocalDateTime;

public record GrowthErrorEvidence(
        long id,
        String title,
        String language,
        String framework,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
