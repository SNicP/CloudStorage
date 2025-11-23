package ru.netology.cloudStorageService.Jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.SecretKey;
import java.util.Date;

@Slf4j
public class JwtTokenUtil {
    private static final long DEFAULT_EXPIRATION_MS = 3_600_000;
    private final SecretKey key;
    private final long expirationMs;

    public JwtTokenUtil(String secret) {
        this(secret, DEFAULT_EXPIRATION_MS);
    }

    public JwtTokenUtil(String secret, long expirationMs) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes());
        this.expirationMs = expirationMs;
        log.debug("Инициализирован JwtTokenUtil с секретным ключом и временем жизни токена: {}ms", expirationMs);
    }

    public String generateToken(String username) {
        log.debug("Генерация JWT токена для пользователя: {}", username);
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
                .setSubject(username)
                .setIssuedAt(now)
                .setExpiration(expiryDate)
                .signWith(key)
                .compact();
    }

    public String extractUsername(String token) {
        log.debug("Извлечение имени пользователя из токена");
        return extractClaims(token).getSubject();
    }

    public boolean validateToken(String token, String username) {
        log.debug("Валидация JWT токена для пользователя: {}", username);
        try {
            Claims claims = extractClaims(token);
            boolean isValid = claims.getSubject().equals(username) &&
                    claims.getExpiration().after(new Date());
            log.trace("Результат валидации токена: {}", isValid);
            return isValid;
        } catch (JwtException | IllegalArgumentException e) {
            log.error("Ошибка при валидации JWT токена", e);
            return false;
        }
    }

    public Claims extractClaims(String token) {
        log.debug("Извлечение данных из JWT токена");
        try {
            return Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
        } catch (JwtException e) {
            log.error("Ошибка при извлечении данных из JWT токена", e);
            throw e;
        }
    }
}
