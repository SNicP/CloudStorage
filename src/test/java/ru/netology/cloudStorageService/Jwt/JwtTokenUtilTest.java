package ru.netology.cloudStorageService.Jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.crypto.spec.SecretKeySpec;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

public class JwtTokenUtilTest {

    private JwtTokenUtil jwtUtil;
    private final String secret = "MySuperSecretKeyForJwtTesting123!";

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtTokenUtil(secret);
    }

    @Test
    void testGenerateTokenAndUsernameExtraction() {
        String username = "testuser";
        String token = jwtUtil.generateToken(username);

        assertThat(token).isNotNull().isNotEmpty();

        String extractedUsername = jwtUtil.extractUsername(token);
        assertThat(extractedUsername).isEqualTo(username);
    }

    @Test
    void testValidateValidToken() {
        String username = "validuser";
        String token = jwtUtil.generateToken(username);
        boolean valid = jwtUtil.validateToken(token, username);
        assertThat(valid).isTrue();
    }

    @Test
    void testValidateExpiredToken() {
        String expiredToken = Jwts.builder()
                .setSubject("expireduser")
                .setIssuedAt(new Date(System.currentTimeMillis() - 3600000))
                .setExpiration(new Date(System.currentTimeMillis() - 1000))
                .signWith(new SecretKeySpec(secret.getBytes(), SignatureAlgorithm.HS256.getJcaName()), SignatureAlgorithm.HS256)
                .compact();

        boolean valid = jwtUtil.validateToken(expiredToken, "expireduser");
        assertThat(valid).isFalse();
    }

    @Test
    void testValidateMalformedToken() {
        boolean valid = jwtUtil.validateToken("this.is.not.a.valid.token", "anyuser");
        assertThat(valid).isFalse();
    }

    @Test
    void testExtractClaims() {
        String token = jwtUtil.generateToken("claimuser");
        Claims claims = jwtUtil.extractClaims(token);
        assertThat(claims).isNotNull();
        assertThat(claims.getSubject()).isEqualTo("claimuser");
    }
}
