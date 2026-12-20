package com.devlogix.troubleshooting.controller;

import com.devlogix.common.exception.BusinessException;
import com.devlogix.common.exception.ErrorCode;
import com.devlogix.common.response.ApiResponse;
import com.devlogix.troubleshooting.domain.Troubleshooting;
import com.devlogix.troubleshooting.dto.FavoriteRequest;
import com.devlogix.troubleshooting.dto.TroubleshootingRequest;
import com.devlogix.troubleshooting.service.TroubleshootingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TroubleshootingController {

    private final TroubleshootingService service;

    @PostMapping("/errors/{errorId}/troubleshootings")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Troubleshooting> create(@AuthenticationPrincipal Jwt jwt, @PathVariable String errorId,
                                              @Valid @RequestBody TroubleshootingRequest body) {
        return ApiResponse.success("트러블슈팅 등록 성공", service.create(user(jwt), positive(errorId), body));
    }

    @GetMapping("/errors/{errorId}/troubleshootings")
    public ApiResponse<List<Troubleshooting>> byError(@AuthenticationPrincipal Jwt jwt, @PathVariable String errorId) {
        return ApiResponse.success("에러별 트러블슈팅 조회 성공", service.list(user(jwt), positive(errorId), false));
    }

    @GetMapping("/troubleshootings")
    public ApiResponse<List<Troubleshooting>> list(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success("트러블슈팅 조회 성공", service.list(user(jwt), null, false));
    }

    @GetMapping("/troubleshootings/favorites")
    public ApiResponse<List<Troubleshooting>> favorites(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success("즐겨찾기 조회 성공", service.list(user(jwt), null, true));
    }

    @GetMapping("/troubleshootings/{id}")
    public ApiResponse<Troubleshooting> get(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        return ApiResponse.success("트러블슈팅 상세 조회 성공", service.get(user(jwt), positive(id)));
    }

    @PutMapping("/troubleshootings/{id}")
    public ApiResponse<Troubleshooting> update(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                                              @Valid @RequestBody TroubleshootingRequest body) {
        return ApiResponse.success("트러블슈팅 수정 성공", service.update(user(jwt), positive(id), body));
    }

    @PatchMapping("/troubleshootings/{id}/favorite")
    public ApiResponse<Troubleshooting> favorite(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                                                @Valid @RequestBody FavoriteRequest body) {
        return ApiResponse.success("즐겨찾기 변경 성공",
                service.favorite(user(jwt), positive(id), body.isFavorite().asBoolean()));
    }

    @DeleteMapping("/troubleshootings/{id}")
    public ApiResponse<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        service.delete(user(jwt), positive(id));
        return ApiResponse.success("트러블슈팅 삭제 성공");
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
