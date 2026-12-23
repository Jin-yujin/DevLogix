package com.devlogix.troubleshooting.controller;

import com.devlogix.common.response.ApiResponse;
import com.devlogix.troubleshooting.dto.ImprovementAnalysisRequest;
import com.devlogix.troubleshooting.dto.ImprovementAnalysisResponse;
import com.devlogix.troubleshooting.service.ImprovementAnalysisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Troubleshooting AI")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/errors")
@RequiredArgsConstructor
public class ImprovementAnalysisController {
    private final ImprovementAnalysisService service;

    @Operation(summary = "트러블슈팅 개선 효과 분석", operationId = "improvementAnalysis",
            description = "저장되지 않은 Before/After 입력을 GMS로 분석합니다. 분석 결과는 별도 저장하지 않습니다.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
            description = "개선 효과 분석 성공", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
            ref = "#/components/responses/INVALID_INPUT")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
            ref = "#/components/responses/UNAUTHORIZED")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
            ref = "#/components/responses/ERROR_RECORD_NOT_FOUND")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "502",
            ref = "#/components/responses/AI_ANALYSIS_FAILED")
    @PostMapping("/{errorId}/troubleshootings/improvement-analysis")
    public ApiResponse<ImprovementAnalysisResponse> analyze(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "본인 에러 기록 ID", example = "17") @PathVariable Long errorId,
            @Valid @RequestBody ImprovementAnalysisRequest request
    ) {
        Long userId = Long.valueOf(jwt.getSubject());
        return ApiResponse.success("개선 효과 분석 성공", service.analyze(errorId, userId, request));
    }
}
