package com.devlogix;

import com.devlogix.user.mapper.UserMapper;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Date;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@org.springframework.test.context.ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthIntegrationTests extends AuthTestConfig {

    @Autowired MockMvc mvc;
    @Autowired UserMapper users;
    @Autowired PasswordEncoder encoder;
    @Autowired ObjectMapper json;

    private final String email = "member@example.com";
    private final String password = UUID.randomUUID().toString();

    private ResultActions signup() throws Exception {
        return mvc.perform(post("/api/auth/signup").contentType("application/json")
                .content("""
                        {"email":"%s","password":"%s","nickname":"개발자"}
                        """.formatted(email, password)));
    }

    private ResultActions login(String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType("application/json")
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, password)));
    }

    private ResultActions me(String token) throws Exception {
        return mvc.perform(get("/api/users/me").header("Authorization", "Bearer " + token));
    }

    @Test
    void signupAndDuplicate() throws Exception {
        signup().andExpect(status().isCreated()).andExpect(jsonPath("$.success").value(true));
        String hash = users.findByEmail(email).orElseThrow().getPassword();
        assertNotEquals(password, hash);
        assertTrue(encoder.matches(password, hash));
        signup().andExpect(status().isConflict()).andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void invalidInput() throws Exception {
        mvc.perform(post("/api/auth/signup").contentType("application/json")
                        .content("""
                                {"email":"invalid","password":"%s","nickname":"dev"}
                                """.formatted(password)))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/signup").contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest());
        login("가".repeat(25)).andExpect(status().isBadRequest());
    }

    @Test
    void wrongCredentials() throws Exception {
        login(password).andExpect(status().isUnauthorized());
        signup().andExpect(status().isCreated());
        login(password + "x").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("이메일 또는 비밀번호가 일치하지 않습니다."));
    }

    @Test
    void loginAndProfile() throws Exception {
        signup().andExpect(status().isCreated());
        var result = login(password).andExpect(status().isOk()).andReturn();
        String token = json.readTree(result.getResponse().getContentAsByteArray()).at("/data/accessToken").asString();
        me(token).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").isNumber())
                .andExpect(jsonPath("$.data.email").value(email))
                .andExpect(jsonPath("$.data.nickname").value("개발자"))
                .andExpect(jsonPath("$.data.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.data.password").doesNotExist());
        int start = token.lastIndexOf('.') + 1;
        String tampered = token.substring(0, start) + (token.charAt(start) == 'A' ? 'B' : 'A')
                + token.substring(start + 1);
        me(tampered).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("유효하지 않은 토큰입니다."));
    }

    @Test
    void nicknameUpdateUsesAuthenticatedUser() throws Exception {
        signup().andExpect(status().isCreated());
        var result = login(password).andExpect(status().isOk()).andReturn();
        String token = json.readTree(result.getResponse().getContentAsByteArray()).at("/data/accessToken").asString();

        mvc.perform(put("/api/users/me").header("Authorization", "Bearer " + token)
                        .contentType("application/json").content("""
                                {"nickname":"  새 닉네임  "}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nickname").value("새 닉네임"));
    }

    @Test
    void passwordChangeInvalidatesOldJwtAndAllowsNewLogin() throws Exception {
        signup().andExpect(status().isCreated());
        var result = login(password).andExpect(status().isOk()).andReturn();
        String token = json.readTree(result.getResponse().getContentAsByteArray()).at("/data/accessToken").asString();
        String newPassword = UUID.randomUUID().toString();

        mvc.perform(post("/api/users/me/password").header("Authorization", "Bearer " + token)
                        .contentType("application/json").content("""
                                {"currentPassword":"%s","newPassword":"%s","confirmation":"%s"}
                                """.formatted(password, newPassword, newPassword)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        me(token).andExpect(status().isUnauthorized());
        login(password).andExpect(status().isUnauthorized());
        login(newPassword).andExpect(status().isOk());
    }

    @Test
    void passwordChangeRejectsWrongCurrentAndUnchangedPassword() throws Exception {
        signup().andExpect(status().isCreated());
        var result = login(password).andExpect(status().isOk()).andReturn();
        String token = json.readTree(result.getResponse().getContentAsByteArray()).at("/data/accessToken").asString();
        String newPassword = UUID.randomUUID().toString();

        mvc.perform(post("/api/users/me/password").header("Authorization", "Bearer " + token)
                        .contentType("application/json").content("""
                                {"currentPassword":"wrong","newPassword":"%s","confirmation":"%s"}
                                """.formatted(newPassword, newPassword)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("현재 비밀번호가 올바르지 않습니다."));

        mvc.perform(post("/api/users/me/password").header("Authorization", "Bearer " + token)
                        .contentType("application/json").content("""
                                {"currentPassword":"%s","newPassword":"%s","confirmation":"%s"}
                                """.formatted(password, password, password)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void expiredToken() throws Exception {
        var claims = new JWTClaimsSet.Builder().subject("1")
                .expirationTime(Date.from(Instant.now().minusSeconds(10))).build();
        var jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        jwt.sign(new MACSigner(KEY));
        me(jwt.serialize()).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("만료된 토큰입니다."));
    }

    @Test
    void commonTestEndpointsArePublic() throws Exception {
        mvc.perform(get("/api/test/response"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").value("DevLogix"));
        mvc.perform(get("/api/test/exception"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("요청한 데이터를 찾을 수 없습니다."));
    }

    @Test
    void publicAndProtectedRoutes() throws Exception {
        mvc.perform(get("/api/test")).andExpect(status().isOk());
        mvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
        me("invalid").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("유효하지 않은 토큰입니다."));
    }
}
