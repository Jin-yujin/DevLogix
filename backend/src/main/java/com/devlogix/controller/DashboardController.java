package com.devlogix.controller;

import com.devlogix.common.exception.BusinessException;
import com.devlogix.common.exception.ErrorCode;

import com.devlogix.common.response.ApiResponse;
import com.devlogix.dto.DashboardResponse;
import com.devlogix.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Dashboard")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @Operation(
            summary = "대시보드 통계 조회",
            operationId = "dashboardGet",
            description = """
                    본인의 에러, 트러블슈팅, 해결률,
                    언어별·기간별 통계와 즐겨찾기 건수를 조회합니다.
                    """
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
            responseCode = "200",
            description = "대시보드 조회 성공",
            useReturnTypeSchema = true
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
            responseCode = "400",
            ref = "#/components/responses/INVALID_INPUT"
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
            responseCode = "401",
            ref = "#/components/responses/UNAUTHORIZED"
    )
    @GetMapping
    public ApiResponse<DashboardResponse> getDashboard(

            @Parameter(hidden = true)
            @AuthenticationPrincipal Jwt jwt,

            @Parameter(
                    description = "기간별 통계 조회 일수 (1~90일)",
                    example = "30"
            )
            @RequestParam(name = "days", defaultValue = "30")
            int days) {

	if (days < 1 || days > 90) {
    throw new BusinessException(ErrorCode.INVALID_INPUT);
}
        Long userId = Long.valueOf(jwt.getSubject());

        return ApiResponse.success(
                "대시보드 조회 성공",
                dashboardService.getDashboard(userId, days)
        );
    }
}