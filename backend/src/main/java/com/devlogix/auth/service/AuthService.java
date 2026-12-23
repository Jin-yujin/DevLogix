package com.devlogix.auth.service;

import com.devlogix.auth.dto.LoginRequest;
import com.devlogix.auth.dto.LoginResponse;
import com.devlogix.auth.dto.SignupRequest;
import com.devlogix.auth.security.JwtService;
import com.devlogix.common.exception.BusinessException;
import com.devlogix.common.exception.ErrorCode;
import com.devlogix.user.domain.User;
import com.devlogix.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public void signup(SignupRequest request) {
        validatePasswordLength(request.password());
        if (userMapper.findByEmail(request.email()).isPresent()) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }

        String hash = passwordEncoder.encode(request.password());
        try {
            userMapper.insert(new User(null, request.email(), hash, request.nickname().strip(), 0L));
        } catch (DuplicateKeyException e) {
            // 동시 가입 요청은 DB의 UNIQUE 제약으로 최종 확인한다.
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }
    }

    public LoginResponse login(LoginRequest request) {
        validatePasswordLength(request.password());
        User user = userMapper.findByEmail(request.email())
                .filter(candidate -> passwordEncoder.matches(request.password(), candidate.getPassword()))
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_CREDENTIALS));

        return new LoginResponse(jwtService.issue(user.getId(), user.getTokenVersion()));
    }

    private void validatePasswordLength(String password) {
        // BCrypt 입력 제한은 문자 수가 아닌 UTF-8 바이트 기준이다.
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }
}
