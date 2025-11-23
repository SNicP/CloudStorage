package ru.netology.cloudStorageService.service;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import ru.netology.cloudStorageService.model.RefreshToken;
import ru.netology.cloudStorageService.model.User;
import ru.netology.cloudStorageService.repository.RefreshTokenRepository;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private static final Logger log = LoggerFactory.getLogger(RefreshTokenService.class);

    private final RefreshTokenRepository refreshTokenRepository;

    private static final long REFRESH_TOKEN_DURATION_SEC = 7 * 24 * 3600;

    public String createRefreshToken(User user) {
        log.debug("Создание нового refresh токена для пользователя: {}", user.getLogin());

        refreshTokenRepository.findByUser(user).ifPresent(oldToken -> {
            refreshTokenRepository.delete(oldToken);
            log.debug("Удалён старый refresh токен для пользователя: {}", user.getLogin());
        });

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setToken(UUID.randomUUID().toString());
        refreshToken.setExpiryDate(Instant.now().plusSeconds(REFRESH_TOKEN_DURATION_SEC));

        refreshToken = refreshTokenRepository.save(refreshToken);
        log.info("Успешно создан refresh токен для пользователя: {}, срок действия до: {}",
                user.getLogin(), refreshToken.getExpiryDate());
        return refreshToken.getToken();
    }

    public boolean isValid(String token) {
        log.trace("Проверка валидности токена: {}", token);

        RefreshToken refreshToken = refreshTokenRepository.findByToken(token).orElse(null);
        if (refreshToken == null) {
            log.warn("Токен не найден в базе данных");
            return false;
        }

        boolean isValid = !refreshToken.getExpiryDate().isBefore(Instant.now());
        log.debug("Результат проверки токена {}: {}", token, isValid);
        return isValid;
    }

    public String getLoginFromRefreshToken(String token) {
        log.trace("Получение имени пользователя по токену: {}", token);

        RefreshToken refreshToken = refreshTokenRepository.findByToken(token).orElse(null);
        if (refreshToken != null) {
            String username = refreshToken.getUser().getLogin();
            log.debug("Успешно получено имя пользователя по токену: {}", username);
            return username;
        }

        log.warn("Токен не найден в базе данных");
        return null;
    }

    public void invalidate(String token) {
        log.debug("Попытка инвалидации токена: {}", token);

        refreshTokenRepository.findByToken(token)
                .map(refreshToken -> {
                    refreshTokenRepository.delete(refreshToken);
                    log.info("Токен успешно инвалидирован: {}", token);
                    return refreshToken;
                })
                .orElseGet(() -> {
                    log.warn("Токен не найден при попытке инвалидации: {}", token);
                    return null;
                });
    }
}