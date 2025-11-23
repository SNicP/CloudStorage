package ru.netology.cloudStorageService.service;

import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.crypto.SecretKey;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class TokenServiceTest {

    @InjectMocks
    private TokenService tokenService;

    private final String secretKey = "secretKeyForJWTSigning";

    private final String username = "user1";

    @BeforeEach
    void setUp() {
        SecretKey key = Keys.secretKeyFor(SignatureAlgorithm.HS256);
        tokenService = new TokenService(key);
    }

    @Test
    void generateToken_returnsNonNullToken() {
        String token = tokenService.generateToken(username);
        assertNotNull(token);
    }

    @Test
    void validateToken_validToken_returnsTrue() {
        String token = tokenService.generateToken(username);
        boolean valid = tokenService.validateToken(token, username);
        assertTrue(valid);
    }

    @Test
    void validateToken_invalidToken_returnsFalse() {
        String invalidToken = "invalid.token.value";
        boolean valid = tokenService.validateToken(invalidToken, username);
        assertFalse(valid);
    }

    @Test
    void getUsernameFromToken_returnsCorrectUsername() {
        String token = tokenService.generateToken(username);
        String extractedUsername = tokenService.getUsernameFromToken(token);
        assertEquals(username, extractedUsername);
    }
}
