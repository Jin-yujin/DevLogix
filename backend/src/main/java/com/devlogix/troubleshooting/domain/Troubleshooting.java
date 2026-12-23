package com.devlogix.troubleshooting.domain;

import com.devlogix.attachment.dto.ImageAttachment;
import com.devlogix.troubleshooting.dto.ImprovementAnalysisResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class Troubleshooting {
    private Long id;
    private Long errorRecordId;
    private String errorTitle;
    private String language;
    private String framework;
    @Schema(description = "트러블슈팅 제목")
    private String title;
    @Schema(description = "문제 재현 및 해결 과정")
    private String resolutionNote;
    @Schema(description = "개선 전 코드")
    private String originalCode;
    @Schema(description = "실제로 적용한 개선 후 코드 (AI 제안과 구분)")
    private String improvedCode;
    @Schema(description = "WHY 기록 (필수) · 이 방법을 선택한 이유")
    private String improvementReason;
    @Schema(description = "개선 후 확인한 효과")
    private String improvementEffect;
    @Schema(description = "선택 기타 메모")
    private String otherMemo;
    @Schema(description = "저장된 AI 개선 효과 분석 결과와 입력 변경 여부")
    private ImprovementAnalysisResponse improvementAnalysis;
    @Schema(description = "현재 회원의 즐겨찾기 등록 여부")
    private Boolean isFavorite;
    private List<ImageAttachment> images = new ArrayList<>();
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
