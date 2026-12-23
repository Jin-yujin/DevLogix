package com.devlogix.trash.controller;

import com.devlogix.common.response.ApiResponse;
import com.devlogix.trash.dto.TrashEntry;
import com.devlogix.trash.service.TrashService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Trash")
@SecurityRequirement(name = "bearerAuth")
@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", ref = "#/components/responses/UNAUTHORIZED")
@RestController
@RequestMapping("/api/trash")
@RequiredArgsConstructor
public class TrashController {
    private final TrashService service;

    @Operation(summary = "휴지통 목록")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @GetMapping
    public ApiResponse<List<TrashEntry>> list(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success("휴지통 조회 성공",
                service.list(Long.parseLong(jwt.getSubject())));
    }

    @Operation(summary = "휴지통 기록 복원")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", ref = "#/components/responses/INVALID_INPUT")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", ref = "#/components/responses/NOT_FOUND")
    @PostMapping("/{recordType}/{id}/restore")
    public ApiResponse<Void> restore(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @PathVariable String recordType,
            @PathVariable long id) {
        service.restore(Long.parseLong(jwt.getSubject()), recordType, id);
        return ApiResponse.success("기록을 복원했습니다.");
    }

    @Operation(summary = "휴지통 기록 영구 삭제")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", ref = "#/components/responses/INVALID_INPUT")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", ref = "#/components/responses/NOT_FOUND")
    @DeleteMapping("/{recordType}/{id}")
    public ApiResponse<Void> permanentlyDelete(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @PathVariable String recordType,
            @PathVariable long id) {
        service.permanentlyDelete(Long.parseLong(jwt.getSubject()), recordType, id);
        return ApiResponse.success("기록을 영구 삭제했습니다.");
    }
}
