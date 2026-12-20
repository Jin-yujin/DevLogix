package com.devlogix.troubleshooting.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;

import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;

public record TroubleshootingRequest(
        @NotBlank(message = "제목을 입력해 주세요.") String title,
        String resolutionNote,
        String originalCode,
        String improvedCode,
        @NotBlank(message = "개선 이유를 입력해 주세요.") String improvementReason,
        String improvementEffect
) {
    @AssertTrue(message = "제목은 200자까지 입력할 수 있습니다.")
    public boolean isTitleWithinLimit() {
        return title == null || title.codePointCount(0, title.length()) <= 200;
    }

    @AssertTrue(message = "각 본문은 UTF-8 기준 65,535바이트까지 입력할 수 있습니다.")
    public boolean isTextWithinLimit() {
        return Stream.of(resolutionNote, originalCode, improvedCode, improvementReason, improvementEffect)
                .allMatch(value -> value == null || value.getBytes(StandardCharsets.UTF_8).length <= 65535);
    }
}
