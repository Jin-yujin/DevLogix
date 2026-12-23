package com.devlogix.troubleshooting.domain;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class TroubleshootingImprovementAnalysis {
    private Long id;
    private Long troubleshootingId;
    private String summary;
    private String stability;
    private String performance;
    private String maintainability;
    private String considerations;
    private String suggestedEffect;
    private String modelName;
    private LocalDateTime analyzedAt;
    private String inputHash;
    private String inputSnapshot;
}
