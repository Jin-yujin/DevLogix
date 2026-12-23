package com.devlogix.user.service;

import com.devlogix.common.exception.BusinessException;
import com.devlogix.common.exception.ErrorCode;
import com.devlogix.user.dto.UserResponse;
import com.devlogix.user.dto.NicknameRequest;
import com.devlogix.user.dto.PasswordChangeRequest;
import com.devlogix.user.domain.User;
import com.devlogix.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public UserResponse getProfile(Long id) {
        return userMapper.findProfileById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    @Transactional
    public UserResponse updateNickname(Long id, NicknameRequest request) {
        String nickname = request.nickname().strip();
        if (nickname.isEmpty() || nickname.length() > 50) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        userMapper.updateNickname(id, nickname);
        return getProfile(id);
    }

    @Transactional
    public void changePassword(Long id, PasswordChangeRequest request) {
        validatePasswordLength(request.newPassword());
        if (!request.newPassword().equals(request.confirmation())) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        User user = userMapper.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.INVALID_CURRENT_PASSWORD);
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.PASSWORD_UNCHANGED);
        }

        userMapper.updatePasswordAndIncrementTokenVersion(id, passwordEncoder.encode(request.newPassword()));
    }

    private void validatePasswordLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }
}
