package com.devlogix.controller;

import com.devlogix.common.response.ApiResponse;
import com.devlogix.dto.ErrorRecord;
import com.devlogix.dto.ErrorRequest;
import com.devlogix.service.ErrorRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Error Records")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/errors")
@RequiredArgsConstructor
public class ErrorRecordController {

    private final ErrorRecordService service;

    @Operation(summary = "에러 등록", operationId = "errorCreate",
            description = "JWT 회원의 미해결 에러로 등록합니다.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201",
            description = "에러 등록 성공", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
            ref = "#/components/responses/INVALID_INPUT")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
            ref = "#/components/responses/UNAUTHORIZED")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ErrorRecord> create(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ErrorRequest request) {
        Long userId = Long.valueOf(jwt.getSubject());
        return ApiResponse.success("에러 등록 성공", service.create(userId, request));
    }

    @Operation(summary = "에러 목록 조회", operationId = "errorFindAll",
            description = "본인 기록을 최신순으로 조회합니다. 선택 조건은 모두 함께 적용됩니다.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
            description = "에러 목록 조회 성공", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
            ref = "#/components/responses/INVALID_INPUT")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
            ref = "#/components/responses/UNAUTHORIZED")
    @GetMapping
    public ApiResponse<List<ErrorRecord>> findAll(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "제목, 언어, 프레임워크, 모든 에러 메시지 또는 파일 경로 부분 검색. 대소문자를 구분하지 않으며 앞뒤 공백은 제거합니다.")
            @RequestParam(required = false) String keyword,
            @Parameter(description = "언어 대소문자 무시 부분 검색. 앞뒤 공백은 제거하며 빈 값은 전체 언어를 조회합니다.")
            @RequestParam(required = false) String language,
            @Parameter(description = "해결 상태", schema = @Schema(allowableValues = {"SOLVED", "UNSOLVED"}))
            @RequestParam(required = false) String status) {
        Long userId = Long.valueOf(jwt.getSubject());
        return ApiResponse.success("에러 목록 조회 성공", service.findAll(userId, keyword, language, status));
    }

    @Operation(summary = "에러 상세 조회", operationId = "errorFindById",
            description = "본인이 등록한 에러의 상세 정보를 확인합니다.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
            description = "에러 상세 조회 성공", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
            ref = "#/components/responses/INVALID_INPUT")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
            ref = "#/components/responses/UNAUTHORIZED")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
            ref = "#/components/responses/ERROR_RECORD_NOT_FOUND")
    @GetMapping("/{id}")
    public ApiResponse<ErrorRecord> findById(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "본인 에러 기록 ID (양의 정수)", example = "17") @PathVariable Long id) {
        Long userId = Long.valueOf(jwt.getSubject());
        return ApiResponse.success("에러 상세 조회 성공", service.findById(id, userId));
    }

    @Operation(summary = "에러 수정", operationId = "errorUpdate",
            description = "내용을 전체 교체합니다. 회원과 해결 상태는 변경하지 않습니다.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
            description = "에러 수정 성공", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
            ref = "#/components/responses/INVALID_INPUT")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
            ref = "#/components/responses/UNAUTHORIZED")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
            ref = "#/components/responses/ERROR_RECORD_NOT_FOUND")
    @PutMapping("/{id}")
    public ApiResponse<ErrorRecord> update(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "본인 에러 기록 ID (양의 정수)", example = "17") @PathVariable Long id,
            @Valid @RequestBody ErrorRequest request) {
        Long userId = Long.valueOf(jwt.getSubject());
        return ApiResponse.success("에러 수정 성공", service.update(id, userId, request));
    }

    @Operation(summary = "에러 삭제", operationId = "errorDelete",
            description = "연결된 분석 이력과 트러블슈팅 및 즐겨찾기도 함께 삭제됩니다.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
            description = "에러 삭제 성공", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
            ref = "#/components/responses/INVALID_INPUT")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
            ref = "#/components/responses/UNAUTHORIZED")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
            ref = "#/components/responses/ERROR_RECORD_NOT_FOUND")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "본인 에러 기록 ID (양의 정수)", example = "17") @PathVariable Long id) {
        Long userId = Long.valueOf(jwt.getSubject());
        service.delete(id, userId);
        return ApiResponse.success("에러 삭제 성공");
    }

    @Operation(summary = "해결 상태 변경", operationId = "errorUpdateStatus",
            description = "본인 에러의 상태만 변경합니다.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
            description = "해결 상태 변경 성공", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
            ref = "#/components/responses/INVALID_INPUT")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
            ref = "#/components/responses/UNAUTHORIZED")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
            ref = "#/components/responses/ERROR_RECORD_NOT_FOUND")
    @PatchMapping("/{id}/status")
    public ApiResponse<ErrorRecord> updateStatus(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "본인 에러 기록 ID (양의 정수)", example = "17") @PathVariable Long id,
            @Valid @RequestBody StatusRequest request) {
        Long userId = Long.valueOf(jwt.getSubject());
        return ApiResponse.success("해결 상태 변경 성공", service.updateStatus(id, userId, request.status()));
    }

    public record StatusRequest(
            @Schema(allowableValues = {"UNSOLVED", "SOLVED"}, example = "SOLVED", requiredMode = Schema.RequiredMode.REQUIRED)
            @NotBlank(message = "해결 상태를 입력해 주세요.") String status
    ) {}
}
