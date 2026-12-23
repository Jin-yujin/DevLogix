package com.devlogix.attachment.controller;

import com.devlogix.attachment.dto.ImageContent;
import com.devlogix.attachment.service.ImageAttachmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Images")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/images")
@RequiredArgsConstructor
public class ImageAttachmentController {
    private final ImageAttachmentService service;

    @Operation(summary = "첨부 이미지 조회", operationId = "imageGet",
            description = "로그인 사용자 소유 이미지의 바이너리를 반환합니다. 공개 정적 리소스로 제공하지 않습니다.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
            description = "이미지 바이너리", content = @io.swagger.v3.oas.annotations.media.Content(
            mediaType = "image/*", schema = @io.swagger.v3.oas.annotations.media.Schema(type = "string", format = "binary")))
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
            ref = "#/components/responses/UNAUTHORIZED")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
            ref = "#/components/responses/NOT_FOUND")
    @GetMapping("/{id}")
    public ResponseEntity<byte[]> get(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @PathVariable long id) {
        ImageContent image = service.getContent(Long.parseLong(jwt.getSubject()), id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType))
                .contentLength(image.imageData.length)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + image.fileName + "\"")
                .header("X-Content-Type-Options", "nosniff")
                .body(image.imageData);
    }
}
