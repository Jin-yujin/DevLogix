package com.devlogix.auth.security;

import com.devlogix.user.mapper.UserMapper;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import javax.crypto.spec.SecretKeySpec;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;

@Service
public class JwtService implements JwtDecoder {

    public static final String EXPIRED = "expired_token";
    private final JwtEncoder encoder;
    private final NimbusJwtDecoder decoder;
    private final UserMapper userMapper;

    public JwtService(@Value("${JWT_SECRET}") String secret, UserMapper userMapper) {
        this.userMapper = userMapper;
        byte[] bytes = Base64.getDecoder().decode(secret);
        if (bytes.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET must contain at least 32 Base64-decoded bytes");
        }
        var key = new SecretKeySpec(bytes, "HmacSHA256");
        encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(this::validate);
    }

    public String issue(Long userId) {
        return issue(userId, 0L);
    }

    public String issue(Long userId, Long tokenVersion) {
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder()
                .subject(userId.toString())
                .claim("token_version", tokenVersion)
                .issuedAt(now)
                .expiresAt(now.plus(1, ChronoUnit.HOURS))
                .build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    @Override
    public Jwt decode(String token) {
        Jwt jwt = decoder.decode(token);
        long userId = Long.parseLong(jwt.getSubject());
        Object versionClaim = jwt.getClaims().get("token_version");
        long tokenVersion;
        if (versionClaim == null) {
            tokenVersion = 0L;
        } else if (versionClaim instanceof Number number) {
            tokenVersion = number.longValue();
        } else {
            try {
                tokenVersion = Long.parseLong(versionClaim.toString());
            } catch (NumberFormatException e) {
                throw invalidVersion();
            }
        }

        Long currentVersion = userMapper.findTokenVersionById(userId).orElse(null);
        if (currentVersion == null || tokenVersion != currentVersion) {
            throw invalidVersion();
        }
        return jwt;
    }

    private OAuth2TokenValidatorResult validate(Jwt jwt) {
        if (jwt.getExpiresAt() == null || jwt.getSubject() == null) {
            return invalid();
        }
        try {
            if (Long.parseLong(jwt.getSubject()) <= 0) {
                return invalid();
            }
        } catch (NumberFormatException e) {
            return invalid();
        }
        Instant now = Instant.now();
        if (!now.isBefore(jwt.getExpiresAt())) {
            return OAuth2TokenValidatorResult.failure(new OAuth2Error(EXPIRED));
        }
        if (jwt.getNotBefore() != null && now.isBefore(jwt.getNotBefore())) {
            return invalid();
        }
        return OAuth2TokenValidatorResult.success();
    }

    private OAuth2TokenValidatorResult invalid() {
        return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
    }

    private JwtValidationException invalidVersion() {
        return new JwtValidationException("Invalid token version", List.of(new OAuth2Error("invalid_token")));
    }
}
