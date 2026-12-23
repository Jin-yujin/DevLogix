package com.devlogix.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Schema(description = "에러 기록. details가 있으면 해당 목록이 원본이며, 생략한 구버전 요청은 평면 필드로 단일 상세를 생성합니다.")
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

        @Schema(description = "하위 호환용 평면 에러 메시지. details 생략 시 필수이며, details가 있으면 첫 항목과 동기화합니다.")
        String errorMessage,

        @Schema(description = "하위 호환용 평면 관련 코드. details 생략 시 단일 상세 코드로 사용합니다.")
        String codeSnippet,

        @Schema(description = "에러 상세 목록. 1~10개이며 배열 순서대로 저장합니다.")
        @Size(max = 10, message = "에러 상세 정보는 10개까지 입력할 수 있습니다.")
        List<@jakarta.validation.Valid ErrorDetailRequest> details,

        @Schema(description = "선택 기타 메모 · 최대 5,000자", maxLength = 5000)
        String otherMemo
) {
    public static final int MAX_DETAILS = 10;
    public static final int MAX_FIELD_BYTES = 65535;
    public static final int MAX_TOTAL_BYTES = 262144;

    @Schema(hidden = true)
    @AssertTrue(message = "에러 상세 정보를 1개 이상 입력해 주세요.")
    public boolean isDetailsPresent() {
        return details == null
                ? errorMessage != null && !errorMessage.isBlank()
                : !details.isEmpty();
    }

    @Schema(hidden = true)
    @AssertTrue(message = "상세별 메시지와 코드는 각각 65,535바이트, 전체 입력은 262,144바이트까지 입력할 수 있습니다.")
    public boolean isTextWithinLimit() {
        if (otherMemo != null && otherMemo.codePointCount(0, otherMemo.length()) > 5000) {
            return false;
        }
        long total = bytes(title) + bytes(language) + bytes(framework);
        total += bytes(otherMemo);
        if (details == null) {
            return bytes(errorMessage) <= MAX_FIELD_BYTES
                    && bytes(codeSnippet) <= MAX_FIELD_BYTES
                    && total + bytes(errorMessage) + bytes(codeSnippet) <= MAX_TOTAL_BYTES;
        }

        for (ErrorDetailRequest detail : details) {
            if (detail == null
                    || bytes(detail.errorMessage()) > MAX_FIELD_BYTES
                    || bytes(detail.codeSnippet()) > MAX_FIELD_BYTES) {
                return false;
            }
            total += bytes(detail.filePath()) + bytes(detail.errorMessage()) + bytes(detail.codeSnippet());
        }
        return total <= MAX_TOTAL_BYTES;
    }

    public List<ErrorDetailRequest> normalizedDetails() {
        return details != null
                ? details
                : List.of(new ErrorDetailRequest(null, errorMessage, codeSnippet));
    }

    private long bytes(String value) {
        return value == null ? 0 : value.getBytes(StandardCharsets.UTF_8).length;
    }
}
