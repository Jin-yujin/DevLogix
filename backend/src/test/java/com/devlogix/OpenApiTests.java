package com.devlogix;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class OpenApiTests extends AuthTestConfig {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    void swaggerUiIsPublic() throws Exception {
        mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(get("/swagger-ui/swagger-initializer.js")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs/swagger-config")).andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("/v3/api-docs"));
        mvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/troubleshootings")).andExpect(status().isUnauthorized());
    }

    @Test
    void operationsAndSecurity() throws Exception {
        var result = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn();
        JsonNode doc = json.readTree(result.getResponse().getContentAsByteArray());
        assertEquals("DevLogix API", doc.at("/info/title").asString());
        assertEquals("v1.0.0", doc.at("/info/version").asString());
        var scheme = doc.at("/components/securitySchemes/bearerAuth");
        assertEquals("http", scheme.path("type").asString());
        assertEquals("bearer", scheme.path("scheme").asString());
        assertEquals("JWT", scheme.path("bearerFormat").asString());
        assertTrue(doc.path("security").isEmpty());

        var paths = doc.path("paths");
        assertEquals(28, paths.size(), paths.propertyNames().toString());
        check(paths, "/api/auth/signup", "post", "201", "400", "409");
        check(paths, "/api/auth/login", "post", "200", "400", "401");
        check(paths, "/api/users/me", "get", "200", "401", "404");
        check(paths, "/api/users/me", "put", "200", "400", "401", "404");
        check(paths, "/api/users/me/password", "post", "200", "400", "401", "404");
        check(paths, "/api/errors/{errorId}/troubleshootings", "post", "201", "400", "401", "404", "409");
        check(paths, "/api/errors/{errorId}/troubleshootings", "get", "200", "400", "401", "404");
        check(paths, "/api/troubleshootings", "get", "200", "401");
        check(paths, "/api/troubleshootings/favorites", "get", "200", "401");
        for (String method : Set.of("get", "delete")) {
            check(paths, "/api/troubleshootings/{id}", method, "200", "400", "401", "404");
        }
        check(paths, "/api/troubleshootings/{id}", "put", "200", "400", "401", "404", "409");
        check(paths, "/api/troubleshootings/{id}/favorite", "patch", "200", "400", "401", "404");
        check(paths, "/api/errors", "post", "201", "400", "401");
        check(paths, "/api/errors", "get", "200", "400", "401");
        check(paths, "/api/errors/with-images", "post", "201", "400", "401");
        check(paths, "/api/errors/{id}/with-images", "put", "200", "400", "401", "404");
        check(paths, "/api/errors/{errorId}/troubleshootings/with-images",
                "post", "201", "400", "401", "404", "409");
        check(paths, "/api/troubleshootings/{id}/with-images", "put", "200", "400", "401", "404", "409");
        assertTrue(paths.path("/api/images/{id}").path("get").path("security").toString().contains("bearerAuth"));
        for (String method : Set.of("get", "put", "delete")) {
            check(paths, "/api/errors/{id}", method, "200", "400", "401", "404");
        }
        check(paths, "/api/errors/{id}/status", "patch", "200", "400", "401", "404");
        check(paths, "/api/errors/{id}/analyze", "post", "201", "400", "401", "404", "502");
        check(paths, "/api/errors/{id}/analyses", "get", "200", "400", "401", "404");
        check(paths, "/api/errors/{errorId}/troubleshootings/improvement-analysis",
                "post", "200", "400", "401", "404", "502");
	check(paths, "/api/dashboard", "get", "200", "400", "401");
        assertEquals("Error Records", paths.path("/api/errors").at("/get/tags/0").asString());
        assertEquals("AI Analysis", paths.path("/api/errors/{id}/analyze").at("/post/tags/0").asString());
        assertEquals("Troubleshooting AI",
                paths.path("/api/errors/{errorId}/troubleshootings/improvement-analysis")
                        .at("/post/tags/0").asString());
        assertEquals(2, doc.at("/components/schemas/ErrorRequest/required").size());
        assertFalse(paths.toString().contains("/api/test"));
        checkNewOperation(paths, "/api/trash", "get", 0);
        checkNewOperation(paths, "/api/trash/{recordType}/{id}/restore", "post", 2);
        checkNewOperation(paths, "/api/trash/{recordType}/{id}", "delete", 2);
        checkNewOperation(paths, "/api/growth-reports/weekly", "get", 1);
        checkNewOperation(paths, "/api/growth-reports/weekly/statistics", "get", 1);
        checkNewOperation(paths, "/api/growth-reports/weekly/generate", "post", 1);
        checkNewOperation(paths, "/api/growth-reports/weekly/regenerate", "post", 1);
    }

    private void checkNewOperation(JsonNode paths, String path, String method, int parameters) {
        var operation = paths.path(path).path(method);
        assertTrue(operation.path("security").path(0).has("bearerAuth"), path);
        assertEquals(parameters, operation.path("parameters").size(), path);
        assertFalse(operation.has("requestBody"), path);
        assertTrue(operation.path("responses").path("401").has("$ref"), path);
        assertTrue(operation.path("responses").path("200").path("content").path("application/json").has("schema"), path);
    }

    private void check(JsonNode paths, String path, String method, String success, String... errors) {
        var op = paths.path(path).path(method);
        String label = method + " " + path;
        assertFalse(op.isMissingNode(), label);
        assertEquals(!path.startsWith("/api/auth/"), op.path("security").path(0).has("bearerAuth"), label);
        assertEquals(
        path.equals("/api/errors") && method.equals("get") ? 4
                : path.equals("/api/dashboard") ? 1
                : path.contains("{") ? 1 : 0,
        op.path("parameters").size(),
        label
);
        assertEquals(!path.endsWith("/analyze") && Set.of("post", "put", "patch").contains(method), op.has("requestBody"), label);
        var responses = op.path("responses");
        assertEquals(errors.length + 1, responses.size(), label + responses.propertyNames());
        for (String error : errors) assertTrue(responses.path(error).has("$ref"), label + error);
        var content = responses.path(success).path("content");
        assertFalse(content.isEmpty(), label);
        var media = content.path("application/json");
        assertTrue(media.has("schema"), label);
        assertTrue(media.at("/example/success").asBoolean(), label);
    }

    @Test
    void responseExamplesAndRequestBodies() throws Exception {
        var result = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn();
        var doc = json.readTree(result.getResponse().getContentAsByteArray());
        var paths = doc.path("paths");
        for (var path : paths) {
            for (var operation : path) {
                if (operation.has("requestBody")) {
                    var body = operation.path("requestBody");
                    if (body.path("content").has("multipart/form-data")) {
                        assertTrue(body.path("content").path("multipart/form-data").has("schema"));
                    } else {
                        assertTrue(body.path("required").asBoolean());
                        assertTrue(body.path("content").path("application/json").path("schema").has("$ref"));
                    }
                }
                for (var response : operation.path("responses")) {
                    if (!response.has("$ref")) continue;
                    var target = doc.at(response.path("$ref").asString().substring(1));
                    var example = target.path("content").path("application/json").path("example");
                    assertTrue(example.path("success").isBoolean());
                    assertFalse(example.path("success").asBoolean());
                    assertFalse(example.path("message").asString().isBlank());
                }
            }
        }
        var login = paths.path("/api/auth/login").path("post").path("responses").path("200")
                .path("content").path("application/json");
        assertEquals("<발급된 JWT>", login.at("/example/data/accessToken").asString());
        assertTrue(login.at("/schema/$ref").asString().contains("LoginResponse"));
        assertFalse(doc.toString().contains("JWT_SECRET"));
    }

    @Test
    void actualRequestSchemas() throws Exception {
        var result = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn();
        var schemas = json.readTree(result.getResponse().getContentAsByteArray()).at("/components/schemas");
        assertEquals(100, schemas.at("/SignupRequest/properties/email/maxLength").asInt());
        assertEquals(50, schemas.at("/SignupRequest/properties/nickname/maxLength").asInt());
        assertEquals(3, schemas.at("/SignupRequest/required").size());
        assertEquals(2, schemas.at("/LoginRequest/required").size());
        assertEquals(50, schemas.at("/NicknameRequest/properties/nickname/maxLength").asInt());
        assertEquals(3, schemas.at("/PasswordChangeRequest/required").size());
        var record = schemas.path("TroubleshootingRequest");
        assertEquals(8, record.path("properties").size());
        assertTrue(record.at("/properties/improvementAnalysis/$ref").asString().contains("ImprovementAnalysisResponse"));
        assertEquals(200, record.at("/properties/title/maxLength").asInt());
        assertEquals(5000, record.at("/properties/otherMemo/maxLength").asInt());
        assertTrue(record.path("required").toString().contains("improvementReason"));
        assertTrue(record.path("required").toString().contains("title"));
        assertEquals(1, schemas.at("/FavoriteRequest/properties").size());
        assertEquals("boolean", schemas.at("/FavoriteRequest/properties/isFavorite/type").asString());
        assertEquals("isFavorite", schemas.at("/FavoriteRequest/required/0").asString());
        assertTrue(schemas.at("/ErrorRequest/properties/details/items/$ref").asString()
                .contains("ErrorDetailRequest"));
        assertEquals(3, schemas.at("/ErrorDetailRequest/properties").size());
        assertEquals(4, schemas.at("/ImprovementAnalysisRequest/properties").size());
        assertEquals(2, schemas.at("/ImprovementAnalysisRequest/required").size());
        var analysis = schemas.at("/ImprovementAnalysisResponse/properties");
        assertEquals(12, analysis.size());
        assertTrue(analysis.has("analysisProof"));
        assertTrue(analysis.has("inputSnapshot"));
        assertTrue(analysis.has("analyzedAt"));
    }
}
