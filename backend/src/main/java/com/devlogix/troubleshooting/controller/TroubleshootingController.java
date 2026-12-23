package com.devlogix.troubleshooting.controller;

import com.devlogix.common.exception.BusinessException;
import com.devlogix.common.exception.ErrorCode;
import com.devlogix.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.devlogix.troubleshooting.domain.Troubleshooting;
import com.devlogix.troubleshooting.dto.FavoriteRequest;
import com.devlogix.troubleshooting.dto.TroubleshootingRequest;
import com.devlogix.troubleshooting.service.TroubleshootingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Troubleshooting")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TroubleshootingController {

    private final TroubleshootingService service;

    @Operation(summary = "트러블슈팅 등록", operationId = "create",
            description = "본인 에러에 해결 과정과 WHY를 기록합니다. 에러 상태는 변경하지 않습니다.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201",
            description = "트러블슈팅 등록 성공", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
            ref = "#/components/responses/INVALID_INPUT")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
            ref = "#/components/responses/UNAUTHORIZED")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
            ref = "#/components/responses/ERROR_RECORD_NOT_FOUND")
    @PostMapping("/errors/{errorId}/troubleshootings")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
            ref = "#/components/responses/AI_ANALYSIS_STALE")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Troubleshooting> create(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "본인 에러 기록 ID (양의 정수)", example = "17") @PathVariable String errorId,
            @Valid @RequestBody TroubleshootingRequest body) {
        return ApiResponse.success("트러블슈팅 등록 성공", service.create(user(jwt), positive(errorId), body));
    }

    @Operation(summary = "이미지와 함께 트러블슈팅 등록", operationId = "createWithImages",
            description = "JPEG, PNG 또는 WebP 이미지(최대 5장)를 트러블슈팅과 같은 DB 트랜잭션으로 저장합니다.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201",
            description = "트러블슈팅과 이미지 저장 성공", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
            ref = "#/components/responses/INVALID_INPUT")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
            ref = "#/components/responses/UNAUTHORIZED")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
            ref = "#/components/responses/ERROR_RECORD_NOT_FOUND")
    @PostMapping(path = "/errors/{errorId}/troubleshootings/with-images",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
            ref = "#/components/responses/AI_ANALYSIS_STALE")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Troubleshooting> createWithImages(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "본인 에러 기록 ID (양의 정수)", example = "17") @PathVariable String errorId,
            @Valid @RequestPart("request") TroubleshootingRequest body,
            @RequestPart(value = "images", required = false) List<MultipartFile> images) {
        return ApiResponse.success("트러블슈팅 등록 성공",
                service.create(user(jwt), positive(errorId), body, images));
    }

    @Operation(summary = "에러별 목록 조회", operationId = "byError",
            description = "본인 에러에 연결된 기록을 최신순으로 반환합니다. WHY는 최대 180자이며 코드와 해결 과정, 효과는 상세에서 조회합니다.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
            description = "에러별 트러블슈팅 조회 성공", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
            ref = "#/components/responses/INVALID_INPUT")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
            ref = "#/components/responses/UNAUTHORIZED")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
            ref = "#/components/responses/ERROR_RECORD_NOT_FOUND")
    @GetMapping("/errors/{errorId}/troubleshootings")
    public ApiResponse<List<Troubleshooting>> byError(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "본인 에러 기록 ID (양의 정수)", example = "17") @PathVariable String errorId) {
        return ApiResponse.success("에러별 트러블슈팅 조회 성공", service.list(user(jwt), positive(errorId), false));
    }

    @Operation(summary = "내 전체 목록 조회", operationId = "list",
            description = "내 기록을 최신순으로 반환합니다. WHY는 최대 180자이며 코드와 해결 과정, 효과는 상세에서 조회합니다.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
            description = "트러블슈팅 조회 성공", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
            ref = "#/components/responses/UNAUTHORIZED")
    @GetMapping("/troubleshootings")
    public ApiResponse<List<Troubleshooting>> list(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success("트러블슈팅 조회 성공", service.list(user(jwt), null, false));
    }

    @Operation(summary = "즐겨찾기 목록 조회", operationId = "favorites",
            description = "내가 즐겨찾기한 기록만 최신순으로 반환합니다. WHY는 최대 180자이며 코드와 해결 과정, 효과는 상세에서 조회합니다.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
            description = "즐겨찾기 조회 성공", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
            ref = "#/components/responses/UNAUTHORIZED")
    @GetMapping("/troubleshootings/favorites")
    public ApiResponse<List<Troubleshooting>> favorites(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success("즐겨찾기 조회 성공", service.list(user(jwt), null, true));
    }

    @Operation(summary = "트러블슈팅 상세 조회", operationId = "get",
            description = "본인 기록의 개선 전후 코드, WHY, 해결 과정과 효과를 확인합니다.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
            description = "트러블슈팅 상세 조회 성공", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
            ref = "#/components/responses/INVALID_INPUT")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
            ref = "#/components/responses/UNAUTHORIZED")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
            ref = "#/components/responses/TROUBLESHOOTING_NOT_FOUND")
    @GetMapping("/troubleshootings/{id}")
    public ApiResponse<Troubleshooting> get(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "본인 트러블슈팅 ID (양의 정수)", example = "42") @PathVariable String id) {
        return ApiResponse.success("트러블슈팅 상세 조회 성공", service.get(user(jwt), positive(id)));
    }

    @Operation(summary = "트러블슈팅 수정", operationId = "update",
            description = "본인 기록을 전체 교체합니다. 생략한 선택 항목은 null이 됩니다. 연결 에러와 즐겨찾기는 유지합니다.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
            description = "트러블슈팅 수정 성공", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
            ref = "#/components/responses/INVALID_INPUT")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
            ref = "#/components/responses/UNAUTHORIZED")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
            ref = "#/components/responses/TROUBLESHOOTING_NOT_FOUND")
    @PutMapping("/troubleshootings/{id}")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
            ref = "#/components/responses/AI_ANALYSIS_STALE")
    public ApiResponse<Troubleshooting> update(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "본인 트러블슈팅 ID (양의 정수)", example = "42") @PathVariable String id,
            @Valid @RequestBody TroubleshootingRequest body) {
        return ApiResponse.success("트러블슈팅 수정 성공", service.update(user(jwt), positive(id), body));
    }

    @Operation(summary = "이미지와 함께 트러블슈팅 수정", operationId = "updateWithImages",
            description = "유지할 이미지 ID와 새 이미지를 지정합니다. 텍스트 변경과 이미지 저장은 같은 DB 트랜잭션으로 처리됩니다.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
            description = "트러블슈팅과 이미지 수정 성공", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
            ref = "#/components/responses/INVALID_INPUT")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
            ref = "#/components/responses/UNAUTHORIZED")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
            ref = "#/components/responses/TROUBLESHOOTING_NOT_FOUND")
    @PutMapping(path = "/troubleshootings/{id}/with-images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
            ref = "#/components/responses/AI_ANALYSIS_STALE")
    public ApiResponse<Troubleshooting> updateWithImages(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "본인 트러블슈팅 ID (양의 정수)", example = "42") @PathVariable String id,
            @Valid @RequestPart("request") TroubleshootingRequest body,
            @RequestPart(value = "keepImageIds", required = false) List<Long> keepImageIds,
            @RequestPart(value = "images", required = false) List<MultipartFile> images) {
        return ApiResponse.success("트러블슈팅 수정 성공",
                service.updateWithImages(user(jwt), positive(id), body, keepImageIds, images));
    }

    @Operation(summary = "즐겨찾기 상태 변경", operationId = "favorite",
            description = "본인 기록에 원하는 상태를 지정합니다. 동일 요청을 반복해도 상태는 뒤집히지 않습니다.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
            description = "즐겨찾기 변경 성공", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
            ref = "#/components/responses/INVALID_INPUT")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
            ref = "#/components/responses/UNAUTHORIZED")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
            ref = "#/components/responses/TROUBLESHOOTING_NOT_FOUND")
    @PatchMapping("/troubleshootings/{id}/favorite")
    public ApiResponse<Troubleshooting> favorite(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "본인 트러블슈팅 ID (양의 정수)", example = "42") @PathVariable String id,
            @Valid @RequestBody FavoriteRequest body) {
        return ApiResponse.success("즐겨찾기 변경 성공",
                service.favorite(user(jwt), positive(id), body.isFavorite().asBoolean()));
    }

    @Operation(summary = "트러블슈팅 삭제", operationId = "delete",
            description = "본인 기록을 7일 보관되는 휴지통으로 이동합니다. 연결 에러의 상태는 변경하지 않습니다.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
            description = "휴지통 이동 성공", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
            ref = "#/components/responses/INVALID_INPUT")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
            ref = "#/components/responses/UNAUTHORIZED")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
            ref = "#/components/responses/TROUBLESHOOTING_NOT_FOUND")
    @DeleteMapping("/troubleshootings/{id}")
    public ApiResponse<Void> delete(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "본인 트러블슈팅 ID (양의 정수)", example = "42") @PathVariable String id) {
        service.delete(user(jwt), positive(id));
        return ApiResponse.success("휴지통으로 이동했습니다.");
    }

    private long user(Jwt jwt) {
        return Long.parseLong(jwt.getSubject());
    }

    private long positive(String value) {
        try {
            long id = Long.parseLong(value);
            if (id > 0) return id;
        } catch (NumberFormatException ignored) {
            // 숫자가 아니거나 BIGINT 범위를 벗어난 경우에도 같은 400 응답을 반환한다.
        }
        throw new BusinessException(ErrorCode.INVALID_INPUT);
    }
}
