package com.devlogix.user.controller;

import com.devlogix.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.devlogix.user.dto.UserResponse;
import com.devlogix.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "User")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "내 정보 조회", operationId = "me",
            description = "JWT의 회원 ID로 로그인한 회원의 공개 프로필을 조회합니다.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
            description = "회원 정보 조회 성공", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
            ref = "#/components/responses/UNAUTHORIZED")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
            ref = "#/components/responses/USER_NOT_FOUND")
    @GetMapping("/api/users/me")
    public ApiResponse<UserResponse> me(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success("회원 정보 조회 성공", userService.getProfile(Long.valueOf(jwt.getSubject())));
    }
}
