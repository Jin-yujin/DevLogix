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
        error(components, ErrorCode.NOT_FOUND, "요청한 기록이 없거나 현재 사용자가 접근할 수 없음");
        error(components, ErrorCode.DUPLICATE_EMAIL, "이미 가입된 이메일");
        error(components, ErrorCode.AI_ANALYSIS_STALE, "저장 요청과 AI 분석의 입력이 다름");
        error(components, ErrorCode.INVALID_CREDENTIALS, "이메일 또는 비밀번호 불일치");
        error(components, ErrorCode.INVALID_CURRENT_PASSWORD, "현재 비밀번호 불일치");
        error(components, ErrorCode.PASSWORD_UNCHANGED, "새 비밀번호가 기존 비밀번호와 동일");
        error(components, ErrorCode.UNAUTHORIZED, "토큰 누락, 만료 또는 검증 실패");
        error(components, ErrorCode.AI_ANALYSIS_FAILED, "GMS 설정, 통신 또는 분석 결과 오류");
        error(components, ErrorCode.USER_NOT_FOUND, "토큰에 해당하는 회원 없음");
        error(components, ErrorCode.NOT_FOUND, "이미지가 없거나 다른 회원의 이미지");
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
                case "errorCreate", "errorUpdate", "errorFindById",
                     "errorCreateWithImages", "errorUpdateWithImages" -> data = errorExample("UNSOLVED");
                case "errorUpdateStatus" -> data = errorExample("SOLVED");
                case "errorFindAll" -> data = List.of(errorExample("UNSOLVED"));
                case "aiAnalyze" -> data = analysisExample();
                case "improvementAnalysis" -> data = improvementAnalysisExample();
                case "dashboardGet" -> data = dashboardExample();
                case "aiFindAll" -> data = List.of(analysisExample());
                case "signup", "delete", "errorDelete" -> data = null;
                case "login" -> data = Map.of("accessToken", "<발급된 JWT>");
                case "me", "updateMyNickname" -> data = Map.of(
                        "id", 1, "email", "member@example.com", "nickname", "Developer",
                        "createdAt", "2026-12-21T12:00:00"
                );
                case "changeMyPassword" -> data = null;
                case "list", "byError", "favorites" ->
                        data = List.of(recordExample(true, "favorites".equals(operation.getOperationId())));
                case "create", "get", "update", "favorite", "createWithImages", "updateWithImages" ->
                        data = recordExample(false, "favorite".equals(operation.getOperationId()));
                default -> { return; }
            }
            response.getContent().values().forEach(media ->
                    media.setExample(envelope(true, response.getDescription(), data)));
        }));
    }

    private Map<String, Object> errorExample(String status) {
        Map<String, Object> example = new LinkedHashMap<>();
        example.put("id", 17);
        example.put("userId", 1);
        example.put("title", "검색 결과 렌더링 오류");
        example.put("language", "JavaScript");
        example.put("framework", "Vue");
        example.put("errorMessage", "Cannot read properties of undefined");
        example.put("codeSnippet", "rows[0].name");
        example.put("otherMemo", "재현 환경과 추가 관찰");
        example.put("details", List.of(Map.of(
                "id", 31,
                "errorRecordId", 17,
                "filePath", "src/components/Search.vue",
                "errorMessage", "Cannot read properties of undefined",
                "codeSnippet", "rows[0].name",
                "sortOrder", 0
        )));
        example.put("status", status);
        example.put("createdAt", "2026-12-21T12:00:00");
        example.put("updatedAt", "2026-12-21T12:00:00");
        example.put("images", List.of(Map.of(
                "id", 81,
                "fileName", "image.png",
                "contentType", "image/png",
                "sizeBytes", 2048,
                "sortOrder", 0,
                "createdAt", "2026-12-21T12:00:00"
        )));
        return example;
    }

    private Map<String, Object> dashboardExample() {
        Map<String, Object> example = new LinkedHashMap<>();
        example.put("periodDays", 30);
        example.put("periodStart", "2026-11-23");
        example.put("periodEnd", "2026-12-22");
        example.put("totalErrors", 3);
        example.put("totalTroubleshootings", 2);
        example.put("solvedErrors", 2);
        example.put("unsolvedErrors", 1);
        example.put("resolutionRate", 66.7);
        example.put("favoriteCount", 1);
        example.put("errorsWithTroubleshooting", 1);
        example.put("troubleshootingRate", 33.3);
        example.put("errorsWithAiAnalysis", 2);
        example.put("aiAnalysisRate", 66.7);
        example.put("solvedWithoutTroubleshooting", 1);
        example.put("aiWithoutTroubleshooting", 1);
        example.put("languageStats", List.of(Map.of(
                "language", "Java", "count", 2, "solvedCount", 1,
                "unsolvedCount", 1, "resolutionRate", 50.0
        )));
        example.put("frameworkStats", List.of(Map.of("framework", "Spring Boot", "count", 2)));
        example.put("dailyStats", List.of(Map.of("date", "2026-12-22", "count", 1)));
        example.put("dailyTroubleshootingStats", List.of(Map.of("date", "2026-12-22", "count", 1)));

        Map<String, Object> changes = new LinkedHashMap<>();
        changes.put("currentErrorCount", 1);
        changes.put("previousErrorCount", 0);
        changes.put("errorCountChange", 1);
        changes.put("errorChangePercent", null);
        changes.put("currentTroubleshootingCount", 1);
        changes.put("previousTroubleshootingCount", 0);
        changes.put("troubleshootingCountChange", 1);
        changes.put("troubleshootingChangePercent", null);
        example.put("periodChanges", changes);
        example.put("oldestUnresolvedErrors", List.of());
        example.put("recentUnresolvedErrors", List.of());
        example.put("recentErrors", List.of());
        example.put("recentTroubleshootings", List.of());
        example.put("recentAiAnalyses", List.of());
        example.put("favoriteTroubleshootings", List.of());
        example.put("recommendations", List.of("해결된 에러를 트러블슈팅으로 정리해 보세요."));
        return example;
    }

    private Map<String, Object> improvementAnalysisExample() {
        return Map.of(
                "summary", "Before와 After의 실제 변경 내용을 요약했습니다.",
                "stability", "입력 검증을 통해 잘못된 상태를 조기에 차단합니다.",
                "performance", "측정 자료가 없어 성능 효과를 판단할 수 없습니다.",
                "maintainability", "검증 로직이 명확해져 변경 지점을 찾기 쉽습니다.",
                "considerations", "기존 입력 사례를 회귀 테스트해야 합니다.",
                "suggestedEffect", "입력 검증을 추가해 잘못된 상태를 저장 전에 차단하도록 개선했습니다."
        );
    }

    private Map<String, Object> analysisExample() {
        return Map.of("id", 3, "errorRecordId", 17, "rootCause", "검색 결과가 비어 있습니다.",
                "explanation", "첫 번째 항목이 없어 속성을 읽을 수 없습니다.",
                "solution", "항목이 있는지 확인하세요.", "suggestedCode", "rows[0]?.name ?? ''",
                "modelName", "gpt-4o-mini", "createdAt", "2026-12-21T12:05:00");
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
        row.put("otherMemo", summary ? null : "확인한 실행 환경");
        row.put("images", List.of());
        row.put("isFavorite", favorite);
        row.put("createdAt", "2026-12-21T12:00:00");
        row.put("updatedAt", "2026-12-21T12:00:00");
        return row;
    }
}
