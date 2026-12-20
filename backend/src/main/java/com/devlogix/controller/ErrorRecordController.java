
package com.devlogix.controller;

import com.devlogix.dto.ErrorRecord;
import com.devlogix.dto.ErrorRequest;
import com.devlogix.service.ErrorRecordService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/errors")
public class ErrorRecordController {

    private final ErrorRecordService errorRecordService;

    public ErrorRecordController(ErrorRecordService errorRecordService) {
        this.errorRecordService = errorRecordService;
    }

    // 1. 에러 등록
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ErrorRecord create(
            @Valid @RequestBody ErrorRequest request,
            Principal principal
    ) {

        return errorRecordService.create(
                getUserId(principal), request);
    }

    // 2. 에러 목록 조회, 검색 및 필터링
    @GetMapping
    public List<ErrorRecord> findAll(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "language", required = false) String language,
            @RequestParam(value = "status", required = false) String status,
            Principal principal
    ) {

        return errorRecordService.findAll(
                getUserId(principal), keyword, language, status);
    }

    // 3. 에러 상세 조회
    @GetMapping("/{id}")
    public ErrorRecord findById(
            @PathVariable("id") Long id,
            Principal principal
    ) {

        return errorRecordService.findById(
                id, getUserId(principal));
    }

    // 4. 에러 수정
    @PutMapping("/{id}")
    public ErrorRecord update(
            @PathVariable("id") Long id,
            @Valid @RequestBody ErrorRequest request,
            Principal principal
    ) {

        return errorRecordService.update(
                id, getUserId(principal), request);
    }

    // 5. 에러 삭제
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable("id") Long id,
            Principal principal
    ) {

        errorRecordService.delete(id, getUserId(principal));
    }

    // 6. 해결 상태 변경
    @PatchMapping("/{id}/status")
    public ErrorRecord updateStatus(
            @PathVariable("id") Long id,
            @Valid @RequestBody StatusRequest request,
            Principal principal
    ) {

        return errorRecordService.updateStatus(
                id, getUserId(principal), request.status());
    }

    // 해결 상태 요청 데이터
    public record StatusRequest(@NotBlank String status) {
    }

    // 로그인한 사용자 ID 확인
    private Long getUserId(Principal principal) {

        return errorRecordService.resolveUserId(
                principal == null ? null : principal.getName());
    }
}
