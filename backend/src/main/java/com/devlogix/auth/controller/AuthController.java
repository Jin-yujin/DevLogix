package com.devlogix.auth.controller;

import com.devlogix.auth.dto.LoginRequest;
import com.devlogix.auth.dto.LoginResponse;
import com.devlogix.auth.dto.SignupRequest;
import com.devlogix.auth.service.AuthService;
import com.devlogix.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Auth")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "회원가입", operationId = "signup",
            description = "이메일과 닉네임으로 회원을 등록합니다. 인증은 필요하지 않습니다.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201",
            description = "회원가입 성공", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
            ref = "#/components/responses/INVALID_INPUT")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
            ref = "#/components/responses/DUPLICATE_EMAIL")
    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Void> signup(@Valid @RequestBody SignupRequest request) {
        authService.signup(request);
        return ApiResponse.success("회원가입 성공");
    }

    @Operation(summary = "로그인", operationId = "login",
            description = "인증 없이 이메일과 비밀번호를 확인하고 유효시간 1시간의 Access Token을 발급합니다.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
            description = "로그인 성공", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
            ref = "#/components/responses/INVALID_INPUT")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
            ref = "#/components/responses/INVALID_CREDENTIALS")
    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success("로그인 성공", authService.login(request));
    }
}
