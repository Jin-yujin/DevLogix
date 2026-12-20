package com.devlogix.user.controller;

import com.devlogix.common.response.ApiResponse;
import com.devlogix.user.dto.UserResponse;
import com.devlogix.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/api/users/me")
    public ApiResponse<UserResponse> me(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success("회원 정보 조회 성공", userService.getProfile(Long.valueOf(jwt.getSubject())));
    }
}
