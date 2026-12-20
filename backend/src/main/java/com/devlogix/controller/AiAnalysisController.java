package com.devlogix.controller;

import com.devlogix.common.response.ApiResponse;
import com.devlogix.dto.AiAnalysis;
import com.devlogix.service.AiAnalysisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "AI Analysis")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/errors")
@RequiredArgsConstructor
public class AiAnalysisController {

    private final AiAnalysisService service;

    @Operation(summary = "AI 분석", operationId = "aiAnalyze",
            description = "본인 에러와 코드를 GMS로 전송하고 분석 이력을 추가합니다. 민감정보 감지 시 400, "
                    + "설정 또는 응답 오류는 502입니다. 재호출 시 사용량이 차감될 수 있습니다.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201",
            description = "AI 분석 성공", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
            ref = "#/components/responses/INVALID_INPUT")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
            ref = "#/components/responses/UNAUTHORIZED")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
            ref = "#/components/responses/ERROR_RECORD_NOT_FOUND")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "502",
            ref = "#/components/responses/AI_ANALYSIS_FAILED")
    @PostMapping("/{id}/analyze")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AiAnalysis> analyze(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "본인 에러 기록 ID (양의 정수)", example = "17") @PathVariable Long id) {
        Long userId = Long.valueOf(jwt.getSubject());
        return ApiResponse.success("AI 분석 성공", service.analyze(id, userId));
    }

    @Operation(summary = "AI 분석 이력 조회", operationId = "aiFindAll",
            description = "본인 에러의 분석 결과를 최신순으로 반환합니다.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
            description = "AI 분석 이력 조회 성공", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
            ref = "#/components/responses/INVALID_INPUT")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
            ref = "#/components/responses/UNAUTHORIZED")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
            ref = "#/components/responses/ERROR_RECORD_NOT_FOUND")
    @GetMapping("/{id}/analyses")
    public ApiResponse<List<AiAnalysis>> findAll(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "본인 에러 기록 ID (양의 정수)", example = "17") @PathVariable Long id) {
        Long userId = Long.valueOf(jwt.getSubject());
        return ApiResponse.success("AI 분석 이력 조회 성공", service.findAll(id, userId));
    }
}
