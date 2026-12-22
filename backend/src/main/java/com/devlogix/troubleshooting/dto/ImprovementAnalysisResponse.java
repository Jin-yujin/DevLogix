package com.devlogix.troubleshooting.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "저장되지 않는 AI 개선 효과 분석 미리보기")
public record ImprovementAnalysisResponse(
        @Schema(example = "널 가능성이 있는 첫 항목을 안전하게 처리했습니다.")
        String summary,
        @Schema(example = "빈 검색 결과에서 속성 접근 예외를 방지할 수 있습니다.")
        String stability,
        @Schema(example = "실행 측정 자료가 없어 성능 개선 여부는 판단할 수 없습니다.")
        String performance,
        @Schema(example = "기본값을 명시해 결과가 없는 경우의 동작을 쉽게 파악할 수 있습니다.")
        String maintainability,
        @Schema(example = "호출부가 null 대신 빈 문자열을 허용하는지 확인하세요.")
        String considerations,
        @Schema(example = "빈 검색 결과에서도 기본값을 반환하도록 처리했습니다.")
        String suggestedEffect
) {}
