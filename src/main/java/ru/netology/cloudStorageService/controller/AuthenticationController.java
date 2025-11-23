package ru.netology.cloudStorageService.controller;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import ru.netology.cloudStorageService.dto.AuthenticationResponse;
import ru.netology.cloudStorageService.dto.LoginRequest;
import ru.netology.cloudStorageService.dto.RefreshTokenRequest;
import ru.netology.cloudStorageService.service.AuthenticationService;

@RestController
@RequiredArgsConstructor
public class AuthenticationController {

    private static final Logger log = LoggerFactory.getLogger(AuthenticationController.class);

    private final AuthenticationService authenticationService;

    @PostMapping("/login")
    public ResponseEntity<AuthenticationResponse> login(@RequestBody LoginRequest request) {
        log.info("Вход по email: {}", request.getLogin());
        AuthenticationResponse authenticationResponse = authenticationService.authenticateAndGenerateTokens(request.getLogin(), request.getPassword());
        return ResponseEntity.ok(authenticationResponse);
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthenticationResponse> refresh(@RequestBody RefreshTokenRequest request) {
        log.info("Запрос обновления access token для refreshToken");
        AuthenticationResponse authenticationResponse = authenticationService.refreshAccessToken(request.getRefreshToken());
        log.debug("Обновленный access token отправлен");
        return ResponseEntity.ok(authenticationResponse);
    }

    @PostMapping("/logout")
    public ResponseEntity<String> logout(@RequestBody RefreshTokenRequest request) {
        log.info("Выход пользователя с refreshToken");
        authenticationService.invalidateRefreshToken(request.getRefreshToken());
        log.debug("Refresh token аннулирован");
        return ResponseEntity.ok("Выход выполнен");
    }
}
