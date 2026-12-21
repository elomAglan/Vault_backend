package com.vault.vault_backend.util;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtUtilTest {

    private JwtUtil jwtUtil;

    private static JwtUtil create(String secret) {
        JwtUtil util = new JwtUtil();
        ReflectionTestUtils.setField(util, "secret", secret);
        ReflectionTestUtils.setField(util, "accessTokenExpiration", 900_000L);
        ReflectionTestUtils.setField(util, "refreshTokenExpiration", 604_800_000L);
        util.init();
        return util;
    }

    @BeforeEach
    void setUp() {
        jwtUtil = create("unit-test-secret-key-with-at-least-32-bytes!!");
    }

    @Test
    void rejectsShortSecret() {
        assertThatThrownBy(() -> create("too-short"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void accessTokenCarriesEmailAndRole() {
        String token = jwtUtil.generateAccessToken("dev@example.com", "USER");

        assertThat(jwtUtil.extractEmail(token)).isEqualTo("dev@example.com");
        assertThat(jwtUtil.extractRole(token)).isEqualTo("USER");
        assertThat(jwtUtil.isTokenValid(token, "dev@example.com")).isTrue();
        assertThat(jwtUtil.isTokenValid(token, "other@example.com")).isFalse();
    }

    @Test
    void sdkAccessTokenIsBoundToItsProject() {
        String token = jwtUtil.generateSdkAccessToken("user@example.com", 42L);
        Claims claims = jwtUtil.extractAllClaims(token);

        assertThat(claims.getSubject()).isEqualTo("user@example.com");
        assertThat(claims.get(JwtUtil.CLAIM_TYPE, String.class)).isEqualTo(JwtUtil.TYPE_SDK_ACCESS);
        assertThat(claims.get(JwtUtil.CLAIM_PROJECT_ID, Long.class)).isEqualTo(42L);
    }

    @Test
    void sdkRefreshTokenHasRefreshType() {
        String token = jwtUtil.generateSdkRefreshToken("user@example.com", 7L);

        assertThat(jwtUtil.extractAllClaims(token).get(JwtUtil.CLAIM_TYPE, String.class))
                .isEqualTo(JwtUtil.TYPE_SDK_REFRESH);
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        String foreign = create("another-secret-key-with-at-least-32-bytes!!")
                .generateAccessToken("dev@example.com", "USER");

        assertThatThrownBy(() -> jwtUtil.extractEmail(foreign))
                .isInstanceOf(io.jsonwebtoken.JwtException.class);
    }

    @Test
    void exposesAccessTokenTtlInSeconds() {
        assertThat(jwtUtil.getAccessTokenTtlSeconds()).isEqualTo(900L);
    }
}
