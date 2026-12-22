package com.devlogix.troubleshooting.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;

import java.nio.charset.StandardCharsets;

@Schema(description = "저장 전 트러블슈팅 코드 개선 효과 분석 요청")
public record ImprovementAnalysisRequest(
        @Schema(description = "실제 적용 전 코드", example = "return rows[0].name",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String originalCode,

        @Schema(description = "실제 적용 후 코드", example = "return rows[0]?.name ?? ''",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String improvedCode,

        @Schema(description = "문제 해결 과정", example = "빈 검색 결과에서 오류를 재현했습니다.")
        String resolutionNote,

        @Schema(description = "이 개선 방법을 선택한 이유", example = "빈 결과에서도 안전하게 처리해야 합니다.")
        String improvementReason
) {
    @AssertTrue(message = "입력 내용은 항목별 UTF-8 65,535바이트, 전체 262,144바이트까지 허용됩니다.")
    @Schema(hidden = true)
    public boolean isWithinLengthLimit() {
        return withinFieldLimit(originalCode)
                && withinFieldLimit(improvedCode)
                && withinFieldLimit(resolutionNote)
                && withinFieldLimit(improvementReason)
                && bytes(originalCode) + bytes(improvedCode)
                + bytes(resolutionNote) + bytes(improvementReason) <= 262144;
    }

    private boolean withinFieldLimit(String value) {
        return bytes(value) <= 65535;
    }

    private int bytes(String value) {
        return value == null ? 0 : value.getBytes(StandardCharsets.UTF_8).length;
    }
}
