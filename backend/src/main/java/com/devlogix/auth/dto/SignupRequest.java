package com.devlogix.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank(message = "이메일은 필수입니다.")
        @Schema(description = "회원 이메일", format = "email", example = "member@example.com",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @Email(message = "이메일 형식이 올바르지 않습니다.")
        @Size(max = 100, message = "이메일은 100자 이하여야 합니다.")
        String email,

        @NotBlank(message = "비밀번호는 필수입니다.")
        @Schema(description = "공백만 입력할 수 없으며 UTF-8 기준 최대 72바이트", format = "password",
                example = "<테스트용 비밀번호 입력>", requiredMode = Schema.RequiredMode.REQUIRED)
        String password,

        @NotBlank(message = "닉네임은 필수입니다.")
        @Size(max = 50, message = "닉네임은 50자 이하여야 합니다.")
        @Schema(description = "회원 닉네임", example = "Developer", requiredMode = Schema.RequiredMode.REQUIRED)
        String nickname
) {
}
