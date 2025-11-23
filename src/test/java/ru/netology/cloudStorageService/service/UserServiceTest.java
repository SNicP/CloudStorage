package ru.netology.cloudStorageService.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import ru.netology.cloudStorageService.exception.UserNotFoundException;
import ru.netology.cloudStorageService.model.User;
import ru.netology.cloudStorageService.repository.UserRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setLogin("testLogin");
        testUser.setPasswordHash("rawPassword");
    }

    @Test
    void validateUser_validCredentials_returnsTrue() {
        when(userRepository.findByLogin("testLogin")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("rawPassword", "rawPassword")).thenReturn(true);

        boolean result = userService.validateUser("testLogin", "rawPassword");

        assertTrue(result);
        verify(userRepository).findByLogin("testLogin");
        verify(passwordEncoder).matches("rawPassword", "rawPassword");
    }

    @Test
    void validateUser_invalidLogin_returnsFalse() {
        when(userRepository.findByLogin("badLogin")).thenReturn(Optional.empty());

        boolean result = userService.validateUser("badLogin", "anyPassword");

        assertFalse(result);
        verify(userRepository).findByLogin("badLogin");
        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Test
    void validateUser_invalidPassword_returnsFalse() {
        when(userRepository.findByLogin("testLogin")).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("wrongPassword", "rawPassword")).thenReturn(false);

        boolean result = userService.validateUser("testLogin", "wrongPassword");

        assertFalse(result);
        verify(userRepository).findByLogin("testLogin");
        verify(passwordEncoder).matches("wrongPassword", "rawPassword");
    }

    @Test
    void findByUsername_userExists_returnsUser() {
        when(userRepository.findByLogin("testLogin")).thenReturn(Optional.of(testUser));

        User user = userService.findByLogin("testLogin");

        assertNotNull(user);
        assertEquals("testLogin", user.getLogin());
        verify(userRepository).findByLogin("testLogin");
    }

    @Test
    void findByUsername_userDoesNotExist_throwsException() {
        when(userRepository.findByLogin("unknown")).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> userService.findByLogin("unknown"));
        verify(userRepository).findByLogin("unknown");
    }

    @Test
    void saveUser_encodesPasswordAndSavesUser() {
        User inputUser = new User();
        inputUser.setPasswordHash("rawPassword");
        User savedUser = new User();
        savedUser.setPasswordHash("encodedPassword");

        when(passwordEncoder.encode("rawPassword")).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        User result = userService.saveUser(inputUser);

        assertNotNull(result);
        assertEquals("encodedPassword", result.getPasswordHash());
        verify(passwordEncoder).encode("rawPassword");
        verify(userRepository).save(any(User.class));
    }
}
