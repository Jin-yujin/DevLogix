package com.devlogix.config;

import com.devlogix.common.exception.ErrorCode;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.BooleanSchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Configuration
@Profile("dev & !prod")
public class OpenApiConfig {

    @Bean
    public OpenAPI devLogixApi() {
        Components components = new Components()
                .addSecuritySchemes("bearerAuth", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
                        .description("로그인 응답의 data.accessToken 값만 입력하세요. Bearer 접두사는 자동으로 붙습니다."))
                .addSchemas("ErrorResponse", new ObjectSchema()
                        .addProperty("success", new BooleanSchema().example(false))
                        .addProperty("message", new StringSchema())
                        .addProperty("data", new Schema<>().type("null")));
        error(components, ErrorCode.INVALID_INPUT, "필수 항목, 형식, 길이 또는 경로 ID 오류");
        error(components, ErrorCode.DUPLICATE_EMAIL, "이미 가입된 이메일");
        error(components, ErrorCode.INVALID_CREDENTIALS, "이메일 또는 비밀번호 불일치");
        error(components, ErrorCode.UNAUTHORIZED, "토큰 누락, 만료 또는 검증 실패");
        error(components, ErrorCode.USER_NOT_FOUND, "토큰에 해당하는 회원 없음");
        error(components, ErrorCode.ERROR_RECORD_NOT_FOUND, "에러 기록이 없거나 다른 회원의 기록");
        error(components, ErrorCode.TROUBLESHOOTING_NOT_FOUND, "트러블슈팅이 없거나 다른 회원의 기록");

        return new OpenAPI().components(components).info(new Info()
                .title("DevLogix API").version("v1.0.0")
                .description("AI 기반 개발자 트러블슈팅 및 지식 관리 서비스\n\nDon't just fix it. Understand it."));
    }

    private void error(Components components, ErrorCode code, String description) {
        var json = new MediaType().schema(new Schema<>().$ref("#/components/schemas/ErrorResponse"))
                .example(envelope(false, code.getMessage(), null));
        components.addResponses(code.name(), new ApiResponse().description(description)
                .content(new Content().addMediaType("application/json", json)));
    }

    private Map<String, Object> envelope(boolean success, String message, Object data) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", success);
        result.put("message", message);
        result.put("data", data);
        return result;
    }

    // 반환 타입에서 생성된 스키마를 유지하면서 실제 공통 응답 형태의 예시를 제공한다.
    @Bean
    public OpenApiCustomizer successExamples() {
        return api -> api.getPaths().values().forEach(path -> path.readOperations().forEach(operation -> {
            var responses = operation.getResponses();
            var response = responses.getOrDefault("200", responses.get("201"));
            if (response == null || response.getContent() == null) return;
            Object data;
            switch (operation.getOperationId()) {
                case "signup", "delete" -> data = null;
                case "login" -> data = Map.of("accessToken", "<발급된 JWT>");
                case "me" -> data = Map.of("id", 1, "email", "member@example.com", "nickname", "Developer");
                case "list", "byError", "favorites" ->
                        data = List.of(recordExample(true, "favorites".equals(operation.getOperationId())));
                case "create", "get", "update", "favorite" ->
                        data = recordExample(false, "favorite".equals(operation.getOperationId()));
                default -> { return; }
            }
            response.getContent().values().forEach(media ->
                    media.setExample(envelope(true, response.getDescription(), data)));
        }));
    }

    private Map<String, Object> recordExample(boolean summary, boolean favorite) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", 42);
        row.put("errorRecordId", 17);
        row.put("errorTitle", "검색 결과 렌더링 오류");
        row.put("language", "JavaScript");
        row.put("framework", "Vue");
        row.put("title", "빈 검색 결과 처리");
        row.put("resolutionNote", summary ? null : "빈 배열로 재현했다.");
        row.put("originalCode", summary ? null : "rows[0].name");
        row.put("improvedCode", summary ? null : "rows[0]?.name ?? ''");
        row.put("improvementReason", "결과가 없어도 화면을 표시해야 한다.");
        row.put("improvementEffect", summary ? null : "빈 결과에서도 화면이 표시된다.");
        row.put("isFavorite", favorite);
        row.put("createdAt", "2026-12-21T12:00:00");
        row.put("updatedAt", "2026-12-21T12:00:00");
        return row;
    }
}
