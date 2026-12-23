package com.devlogix.troubleshooting.dto;

import java.util.List;

public record ImprovementAnalysisSnapshot(
        Long errorId,
        String errorTitle,
        String language,
        String framework,
        List<ErrorDetailSnapshot> errorDetails,
        String originalCode,
        String improvedCode,
        String resolutionNote,
        String improvementReason
) {
    public record ErrorDetailSnapshot(
            String filePath,
            String errorMessage,
            String codeSnippet
    ) {}
}
