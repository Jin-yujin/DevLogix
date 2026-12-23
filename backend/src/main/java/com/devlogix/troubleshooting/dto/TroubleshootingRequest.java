package com.devlogix.troubleshooting.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;

import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;

public record TroubleshootingRequest(
        @Schema(description = "트러블슈팅 제목",
                example = "빈 검색 결과 처리", maxLength = 200, requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "제목을 입력해 주세요.") String title,
        @Schema(description = "문제 재현 및 해결 과정 · UTF-8 최대 65,535바이트",
                example = "빈 배열로 재현했다.")
        String resolutionNote,
        @Schema(description = "개선 전 코드 · UTF-8 최대 65,535바이트",
                example = "rows[0].name")
        String originalCode,
        @Schema(description = "실제로 적용한 개선 후 코드 (AI 제안과 구분) · UTF-8 최대 65,535바이트",
                example = "rows[0]?.name ?? ''")
        String improvedCode,
        @Schema(description = "WHY 기록 (필수) · 이 방법을 선택한 이유 · UTF-8 최대 65,535바이트",
                example = "결과가 없어도 화면을 표시해야 한다.", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "개선 이유를 입력해 주세요.") String improvementReason,
        @Schema(description = "개선 후 확인한 효과 · UTF-8 최대 65,535바이트",
                example = "빈 결과에서도 화면이 표시된다.")
        String improvementEffect,
        @Schema(description = "선택 기타 메모 · 최대 5,000자", maxLength = 5000)
        String otherMemo,
        @Schema(description = "사용자가 저장을 선택한 AI 개선 효과 분석 결과")
        @Valid ImprovementAnalysisResponse improvementAnalysis
) {
    @Schema(hidden = true)
    @AssertTrue(message = "제목은 200자까지 입력할 수 있습니다.")
    public boolean isTitleWithinLimit() {
        return title == null || title.codePointCount(0, title.length()) <= 200;
    }

    @Schema(hidden = true)
    @AssertTrue(message = "각 본문은 UTF-8 기준 65,535바이트까지 입력할 수 있습니다.")
    public boolean isTextWithinLimit() {
        return Stream.of(resolutionNote, originalCode, improvedCode, improvementReason, improvementEffect, otherMemo)
                .allMatch(value -> value == null || value.getBytes(StandardCharsets.UTF_8).length <= 65535);
    }

    @Schema(hidden = true)
    @AssertTrue(message = "기타 메모는 5,000자까지 입력할 수 있습니다.")
    public boolean isOtherMemoWithinLimit() {
        return otherMemo == null || otherMemo.codePointCount(0, otherMemo.length()) <= 5000;
    }
}
