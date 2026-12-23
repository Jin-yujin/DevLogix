package com.devlogix.growth.controller;

import com.devlogix.common.response.ApiResponse;
import com.devlogix.growth.dto.WeeklyGrowthResponse;
import com.devlogix.growth.dto.WeeklyGrowthStats;
import com.devlogix.growth.service.WeeklyGrowthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

import static org.springframework.format.annotation.DateTimeFormat.ISO.DATE;

@RestController
@RequestMapping("/api/growth-reports/weekly")
@Tag(name = "Growth Reports")
@SecurityRequirement(name = "bearerAuth")
@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", ref = "#/components/responses/UNAUTHORIZED")
@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", ref = "#/components/responses/INVALID_INPUT")
@RequiredArgsConstructor
public class WeeklyGrowthController {
    private final WeeklyGrowthService service;

    @Operation(summary = "주간 성장 통계 조회")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @GetMapping("/statistics")
    public ApiResponse<WeeklyGrowthStats> statistics(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "한국 표준시 기준 월요일, 생략 시 현재 주")
            @RequestParam(required = false) @DateTimeFormat(iso = DATE) LocalDate weekStart) {
        return ApiResponse.success("주간 통계 조회 성공", service.statistics(userId(jwt), weekStart));
    }

    @Operation(summary = "저장된 주간 성장 리포트 조회")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @GetMapping
    public ApiResponse<WeeklyGrowthResponse> get(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) @DateTimeFormat(iso = DATE) LocalDate weekStart) {
        return ApiResponse.success("주간 성장 리포트 조회 성공", service.get(userId(jwt), weekStart));
    }

    @Operation(summary = "주간 성장 리포트 생성")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "동일 주 생성 중 또는 원본 기록 변경")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "502", ref = "#/components/responses/AI_ANALYSIS_FAILED")
    @PostMapping("/generate")
    public ApiResponse<WeeklyGrowthResponse> generate(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) @DateTimeFormat(iso = DATE) LocalDate weekStart) {
        return ApiResponse.success("주간 성장 리포트 요청 완료", service.generate(userId(jwt), weekStart, false));
    }

    @Operation(summary = "주간 성장 리포트 재생성")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "동일 주 생성 중 또는 원본 기록 변경")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "502", ref = "#/components/responses/AI_ANALYSIS_FAILED")
    @PostMapping("/regenerate")
    public ApiResponse<WeeklyGrowthResponse> regenerate(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) @DateTimeFormat(iso = DATE) LocalDate weekStart) {
        return ApiResponse.success("주간 성장 리포트 재요청 완료", service.generate(userId(jwt), weekStart, true));
    }

    private long userId(Jwt jwt) {
        return Long.parseLong(jwt.getSubject());
    }
}
