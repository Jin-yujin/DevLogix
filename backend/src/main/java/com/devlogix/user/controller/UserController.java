package com.devlogix.user.controller;

import com.devlogix.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.devlogix.user.dto.UserResponse;
import com.devlogix.user.dto.NicknameRequest;
import com.devlogix.user.dto.PasswordChangeRequest;
import com.devlogix.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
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

    @Operation(summary = "내 닉네임 변경", operationId = "updateMyNickname")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
            description = "닉네임 변경 성공", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
            ref = "#/components/responses/INVALID_INPUT")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
            ref = "#/components/responses/UNAUTHORIZED")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
            ref = "#/components/responses/USER_NOT_FOUND")
    @PutMapping("/api/users/me")
    public ApiResponse<UserResponse> updateNickname(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody NicknameRequest request) {
        return ApiResponse.success("닉네임 변경 성공",
                userService.updateNickname(Long.valueOf(jwt.getSubject()), request));
    }

    @Operation(summary = "비밀번호 변경", operationId = "changeMyPassword",
            description = "현재 비밀번호를 확인하고 변경 후 기존 JWT를 무효화합니다.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
            description = "비밀번호 변경 성공. 다시 로그인해야 합니다.", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
            ref = "#/components/responses/INVALID_INPUT")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
            ref = "#/components/responses/UNAUTHORIZED")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
            ref = "#/components/responses/USER_NOT_FOUND")
    @PostMapping("/api/users/me/password")
    public ApiResponse<Void> changePassword(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody PasswordChangeRequest request) {
        userService.changePassword(Long.valueOf(jwt.getSubject()), request);
        return ApiResponse.success("비밀번호 변경 성공. 다시 로그인해 주세요.", null);
    }
}
