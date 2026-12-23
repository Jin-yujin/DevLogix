package com.devlogix.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ErrorDetailRequest(
        @Schema(description = "파일명 또는 경로", example = "src/main.js", maxLength = 500)
        @Size(max = 500, message = "파일 경로는 500자까지 입력할 수 있습니다.")
        String filePath,

        @Schema(description = "해당 파일에서 발생한 에러 메시지", example = "Cannot read properties of undefined",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "각 에러 메시지를 입력해 주세요.")
        String errorMessage,

        @Schema(description = "에러와 관련된 코드 · UTF-8 최대 65,535바이트",
                example = "rows[0].name")
        String codeSnippet
) {}
