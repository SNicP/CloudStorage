package ru.netology.cloudStorageService.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import ru.netology.cloudStorageService.dto.UserDTO;
import ru.netology.cloudStorageService.exception.UserNotFoundException;
import ru.netology.cloudStorageService.mapper.UserMapper;
import ru.netology.cloudStorageService.model.User;
import ru.netology.cloudStorageService.service.UserService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {
    @Mock
    private UserService userService;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserController userController;

    private static final String TEST_LOGIN = "test@example.com";
    private static final String TEST_PASSWORD_HASH = "password123";

    private User testUser;
    private UserDTO testUserDto;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setLogin(TEST_LOGIN);
        testUser.setPasswordHash(TEST_PASSWORD_HASH);

        testUserDto = new UserDTO();
        testUserDto.setId(1L);
        testUserDto.setLogin(TEST_LOGIN);
        testUserDto.setPasswordHash(TEST_PASSWORD_HASH);

        lenient().when(userMapper.toDTO(any(User.class))).thenReturn(testUserDto);
    }

    @Test
    void getUserByLoginSuccess() {
        when(userService.findByLogin(TEST_LOGIN)).thenReturn(testUser);

        ResponseEntity<UserDTO> response = userController.getUserByLogin(TEST_LOGIN);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(TEST_LOGIN, response.getBody().getLogin());
        verify(userService).findByLogin(TEST_LOGIN);
        verify(userMapper).toDTO(testUser);
    }

    @Test
    void getUserByLoginUserNotFound() {
        when(userService.findByLogin(TEST_LOGIN)).thenThrow(new UserNotFoundException("Пользователь не найден"));

        ResponseEntity<UserDTO> response = userController.getUserByLogin(TEST_LOGIN);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
        verify(userService).findByLogin(TEST_LOGIN);
        verify(userMapper, never()).toDTO(any(User.class));
    }

    @Test
    void getUserByLoginInternalServerError() {
        when(userService.findByLogin(TEST_LOGIN)).thenThrow(new RuntimeException("Test error"));

        ResponseEntity<UserDTO> response = userController.getUserByLogin(TEST_LOGIN);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNull(response.getBody());
        verify(userService).findByLogin(TEST_LOGIN);
        verify(userMapper, never()).toDTO(any(User.class));
    }

    @Test
    void getUserByLoginEmptyDTO() {
        when(userService.findByLogin(TEST_LOGIN)).thenReturn(testUser);
        when(userMapper.toDTO(any(User.class))).thenReturn(null);

        ResponseEntity<UserDTO> response = userController.getUserByLogin(TEST_LOGIN);

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        assertNull(response.getBody());
        verify(userService).findByLogin(TEST_LOGIN);
        verify(userMapper).toDTO(testUser);
    }
}
