package ru.netology.cloudStorageService.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import ru.netology.cloudStorageService.Jwt.JwtTokenUtil;
import ru.netology.cloudStorageService.dto.AuthenticationResponse;
import ru.netology.cloudStorageService.exception.InvalidPasswordException;
import ru.netology.cloudStorageService.exception.UserNotFoundException;
import ru.netology.cloudStorageService.model.User;
import ru.netology.cloudStorageService.repository.UserRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class AuthenticationServiceTest {

    private UserRepository userRepository;
    private BCryptPasswordEncoder passwordEncoder;
    private JwtTokenUtil jwtTokenUtil;
    private RefreshTokenService refreshTokenService;
    private AuthenticationService authService;

    @BeforeEach
    public void setUp() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = mock(BCryptPasswordEncoder.class);
        jwtTokenUtil = mock(JwtTokenUtil.class);
        refreshTokenService = mock(RefreshTokenService.class);
        authService = new AuthenticationService(userRepository, passwordEncoder, jwtTokenUtil, refreshTokenService);
    }

    @Test
    public void testAuthenticateAndGenerateTokens_Success() {
        String login = "user@example.com";
        String rawPassword = "password";
        String hashedPassword = "hashedPassword";

        User user = new User();
        user.setLogin(login);
        user.setPasswordHash(hashedPassword);

        when(userRepository.findByLogin(login)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(rawPassword, hashedPassword)).thenReturn(true);
        when(jwtTokenUtil.generateToken(anyString())).thenReturn("access-token");
        when(refreshTokenService.createRefreshToken(user)).thenReturn("refresh-token");

        AuthenticationResponse response = authService.authenticateAndGenerateTokens(login, rawPassword);

        assertNotNull(response);
        assertEquals("access-token", response.getAccessToken());
        assertEquals("refresh-token", response.getRefreshToken());
    }


    @Test
    public void testAuthenticateAndGenerateTokens_WrongPassword() {
        String login = "user@example.com";
        String rawPassword = "wrongPassword";
        String hashedPassword = passwordEncoder.encode("password");

        User user = new User();
        user.setLogin(login);
        user.setPasswordHash(hashedPassword);

        when(userRepository.findByLogin(login)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(rawPassword, hashedPassword)).thenReturn(false);

        assertThrows(InvalidPasswordException.class, () -> authService.authenticateAndGenerateTokens(login, rawPassword));
    }

    @Test
    public void testAuthenticateAndGenerateTokens_UserNotFound() {
        when(userRepository.findByLogin(anyString())).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> authService.authenticateAndGenerateTokens("unknown", "password"));
    }
}
