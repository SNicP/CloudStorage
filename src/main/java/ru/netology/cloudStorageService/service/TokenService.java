package ru.netology.cloudStorageService.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.security.Key;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;

@Service
public class TokenService {

    private static final Logger log = LoggerFactory.getLogger(TokenService.class);
    private final Key key;
    private final Set<String> invalidatedTokens = new HashSet<>();
    private static final long EXPIRATION_TIME = 1000 * 60 * 30;

    public TokenService(Key key) {
        this.key = key;
        log.info("Инициализация TokenService завершена");
    }

    public String generateToken(String username) {
        log.debug("Попытка генерации токена для пользователя: {}", username);

        try {
            String token = Jwts.builder()
                    .setSubject(username)
                    .setExpiration(new Date(System.currentTimeMillis() + EXPIRATION_TIME))
                    .signWith(key, SignatureAlgorithm.HS256)
                    .compact();

            log.info("Успешно сгенерирован токен для пользователя: {}", username);
            return token;
        } catch (Exception e) {
            log.error("Ошибка при генерации токена для пользователя: {}. Ошибка: {}",
                    username, e.getMessage());
            throw e;
        }
    }

    public boolean validateToken(String token, String username) {
        log.trace("Проверка валидности токена: {}", token);

        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();

            String tokenUsername = claims.getSubject();
            boolean isValid = tokenUsername.equals(username) &&
                    !claims.getExpiration().before(new Date()) &&
                    !invalidatedTokens.contains(token);

            log.debug("Результат валидации токена: {}", isValid);
            return isValid;
        } catch (Exception e) {
            log.error("Ошибка при валидации токена: {}. Ошибка: {}", token, e.getMessage());
            return false;
        }
    }

    public String getUsernameFromToken(String token) {
        log.trace("Получение имени пользователя из токена: {}", token);

        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();

            String username = claims.getSubject();
            log.debug("Получено имя пользователя из токена: {}", username);
            return username;
        } catch (Exception e) {
            log.error("Ошибка при получении имени пользователя из токена: {}. Ошибка: {}",
                    token, e.getMessage());
            throw e;
        }
    }

    public String extractUsername(String token) {
        log.trace("Извлечение имени пользователя из токена: {}", token);

        try {
            String username = Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token)
                    .getBody()
                    .getSubject();

            log.debug("Извлечено имя пользователя из токена: {}", username);
            return username;
        } catch (Exception e) {
            log.error("Ошибка при извлечении имени пользователя из токена: {}. Ошибка: {}",
                    token, e.getMessage());
            throw e;
        }
    }

    public void invalidateToken(String token) {
        log.debug("Попытка инвалидации токена: {}", token);
        invalidatedTokens.add(token);
        log.info("Токен успешно инвалидирован: {}", token);
    }
}