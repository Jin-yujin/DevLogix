package com.devlogix.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record PasswordChangeRequest(
        @NotBlank(message = "현재 비밀번호는 필수입니다.")
        @Schema(format = "password", example = "<현재 비밀번호>")
        String currentPassword,

        @NotBlank(message = "새 비밀번호는 필수입니다.")
        @Schema(description = "UTF-8 기준 72바이트 이하", format = "password", example = "<새 비밀번호>")
        String newPassword,

        @NotBlank(message = "새 비밀번호 확인은 필수입니다.")
        @Schema(format = "password", example = "<새 비밀번호>")
        String confirmation
) {
}
