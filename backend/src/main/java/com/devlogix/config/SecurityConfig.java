package com.devlogix.config;

import com.devlogix.auth.security.JwtService;
import com.devlogix.common.exception.ErrorCode;
import com.devlogix.common.response.ApiResponse;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final ObjectMapper objectMapper;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService,
                                                   Environment environment) throws Exception {
        AuthenticationEntryPoint unauthorized = (request, response, ex) ->
                writeError(response, authenticationError(ex));
        AccessDeniedHandler forbidden = (request, response, ex) ->
                writeError(response, ErrorCode.FORBIDDEN);

        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> {
                    if (environment.matchesProfiles("dev & !prod")) {
                        auth.requestMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**",
                                "/v3/api-docs", "/v3/api-docs/**").permitAll();
                    }
                    if (environment.matchesProfiles("(dev | test) & !prod")) {
                        auth.requestMatchers(HttpMethod.GET, "/api/test/**").permitAll();
                    }
                    auth.requestMatchers(HttpMethod.POST, "/api/auth/signup", "/api/auth/login").permitAll()
                            .anyRequest().authenticated();
                })
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(unauthorized)
                        .accessDeniedHandler(forbidden))
                // Spring Security가 BearerTokenAuthenticationFilter를 등록한다.
                .oauth2ResourceServer(resource -> resource
                        .jwt(jwt -> jwt.decoder(jwtService))
                        .authenticationEntryPoint(unauthorized)
                        .accessDeniedHandler(forbidden))
                .build();
    }

    private ErrorCode authenticationError(Exception ex) {
        if (ex.getCause() instanceof JwtValidationException validation
                && validation.getErrors().stream().anyMatch(e -> JwtService.EXPIRED.equals(e.getErrorCode()))) {
            return ErrorCode.EXPIRED_TOKEN;
        }
        return ex instanceof OAuth2AuthenticationException ? ErrorCode.INVALID_TOKEN : ErrorCode.UNAUTHORIZED;
    }

    private void writeError(HttpServletResponse response, ErrorCode error) throws IOException {
        response.setStatus(error.getStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), ApiResponse.fail(error.getMessage()));
    }
}
