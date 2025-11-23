package ru.netology.cloudStorageService.service;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import ru.netology.cloudStorageService.Jwt.JwtTokenUtil;
import ru.netology.cloudStorageService.dto.AuthenticationResponse;
import ru.netology.cloudStorageService.exception.InvalidPasswordException;
import ru.netology.cloudStorageService.exception.UserNotFoundException;
import ru.netology.cloudStorageService.model.User;
import ru.netology.cloudStorageService.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private static final Logger log = LoggerFactory.getLogger(AuthenticationService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenUtil jwtTokenUtil;
    private final RefreshTokenService refreshTokenService;

    public AuthenticationResponse authenticateAndGenerateTokens(String login, String password) {
        log.info("Попытка входа пользователя с email: '{}'", login);

        var userOpt = userRepository.findByLogin(login);
        if (userOpt.isEmpty()) {
            log.warn("Пользователь с email '{}' не найден в базе", login);
            throw new UserNotFoundException("Пользователь не найден");
        }

        User user = userOpt.get();

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            log.warn("Неверный пароль для пользователя с email '{}'", login);
            throw new InvalidPasswordException("Неверный пароль");
        }

        String accessToken = jwtTokenUtil.generateToken(user.getLogin());
        String refreshToken = refreshTokenService.createRefreshToken(user);

        log.info("Пользователь с email {} успешно авторизован", login);

        return new AuthenticationResponse(accessToken, refreshToken);
    }



    public AuthenticationResponse refreshAccessToken(String refreshToken) {
        log.info("Запрос обновления access token для refreshToken");

        if (!refreshTokenService.isValid(refreshToken)) {
            log.warn("Попытка обновления токена с некорректным refreshToken: {}", refreshToken);
            throw new BadCredentialsException("Некорректный refresh token");
        }

        String login = refreshTokenService.getLoginFromRefreshToken(refreshToken);
        if (login == null) {
            log.error("Не удалось получить login пользователя из refreshToken");
            throw new BadCredentialsException("Некорректный refresh token");
        }

        String accessToken = jwtTokenUtil.generateToken(login);
        log.info("Успешно сгенерирован новый access token для пользователя {}", login);

        return new AuthenticationResponse(accessToken, refreshToken);
    }


    public void invalidateRefreshToken(String refreshToken) {
        refreshTokenService.invalidate(refreshToken);
    }
}
