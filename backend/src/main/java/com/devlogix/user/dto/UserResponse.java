package com.devlogix.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record UserResponse(
        @Schema(description = "회원 ID", example = "1") Long id,
        @Schema(format = "email", example = "member@example.com") String email,
        @Schema(example = "Developer") String nickname
) {
}
