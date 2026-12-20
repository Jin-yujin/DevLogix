package com.devlogix.troubleshooting.domain;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class Troubleshooting {
    private Long id;
    private Long errorRecordId;
    private String errorTitle;
    private String language;
    private String framework;
    private String title;
    private String resolutionNote;
    private String originalCode;
    private String improvedCode;
    private String improvementReason;
    private String improvementEffect;
    private Boolean isFavorite;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
