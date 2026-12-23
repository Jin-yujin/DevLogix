package com.devlogix.growth.domain;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
public class WeeklyGrowthReport {
    private Long id;
    private Long userId;
    private LocalDate weekStart;
    private LocalDate weekEnd;
    private String statisticsSnapshot;
    private String reportContent;
    private String evidenceSnapshot;
    private String evidenceHash;
    private String modelName;
    private LocalDateTime generatedAt;
}
