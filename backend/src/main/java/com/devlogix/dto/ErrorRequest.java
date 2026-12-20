package com.devlogix.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.nio.charset.StandardCharsets;

public record ErrorRequest(
        @Schema(example = "검색 결과 렌더링 오류", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "제목을 입력해 주세요.") @Size(max = 200, message = "제목은 200자까지 입력할 수 있습니다.")
        String title,

        @Schema(example = "JavaScript", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "언어를 입력해 주세요.") @Size(max = 50, message = "언어는 50자까지 입력할 수 있습니다.")
        String language,

        @Schema(example = "Vue")
        @Size(max = 100, message = "프레임워크는 100자까지 입력할 수 있습니다.")
        String framework,

        @Schema(description = "UTF-8 최대 65,535바이트", example = "Cannot read properties of undefined",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "에러 메시지를 입력해 주세요.")
        String errorMessage,

        @Schema(description = "관련 코드 · UTF-8 최대 65,535바이트", example = "rows[0].name")
        String codeSnippet
) {
    @Schema(hidden = true)
    @AssertTrue(message = "에러 메시지와 코드는 각각 UTF-8 기준 65,535바이트까지 입력할 수 있습니다.")
    public boolean isTextWithinLimit() {
        return withinLimit(errorMessage) && withinLimit(codeSnippet);
    }

    private boolean withinLimit(String value) {
        return value == null || value.getBytes(StandardCharsets.UTF_8).length <= 65535;
    }
}
