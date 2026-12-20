package com.devlogix.auth.controller;

import com.devlogix.auth.dto.LoginRequest;
import com.devlogix.auth.dto.LoginResponse;
import com.devlogix.auth.dto.SignupRequest;
import com.devlogix.auth.service.AuthService;
import com.devlogix.common.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Void> signup(@Valid @RequestBody SignupRequest request) {
        authService.signup(request);
        return ApiResponse.success("회원가입 성공");
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success("로그인 성공", authService.login(request));
    }
}
