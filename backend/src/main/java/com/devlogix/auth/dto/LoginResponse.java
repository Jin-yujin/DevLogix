package com.devlogix.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record LoginResponse(
        @Schema(description = "1시간 유효한 JWT Access Token", example = "<발급된 JWT>") String accessToken
) {
}
