package ru.netology.cloudStorageService.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.netology.cloudStorageService.dto.UserDTO;
import ru.netology.cloudStorageService.exception.UserNotFoundException;
import ru.netology.cloudStorageService.mapper.UserMapper;
import ru.netology.cloudStorageService.model.User;
import ru.netology.cloudStorageService.service.UserService;

@RestController
@RequestMapping("/users")
@Slf4j
public class UserController {
    private final UserService userService;
    private final UserMapper userMapper;

    public UserController(UserService userService, UserMapper userMapper) {
        this.userService = userService;
        this.userMapper = userMapper;
    }

    @GetMapping("/{login}")
    public ResponseEntity<UserDTO> getUserByLogin(@PathVariable String login) {
        try {
            User user = userService.findByLogin(login);
            UserDTO userDTO = userMapper.toDTO(user);

            if (userDTO == null) {
                log.warn("DTO пользователя пустой для login: {}", login);
                return ResponseEntity.noContent().build();
            }

            log.info("Успешно получен пользователь: {}", login);
            return ResponseEntity.ok(userDTO);
        } catch (UserNotFoundException e) {
            log.warn("Пользователь не найден: {}", login);
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        } catch (Exception e) {
            log.error("Ошибка при получении пользователя {}: {}", login, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<Void> handleUserNotFound(UserNotFoundException e) {
        log.warn("Пользователь не найден: {}. Детали ошибки: {}",
                e.getMessage(), e.getClass().getSimpleName());
        return ResponseEntity.notFound().build();
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Void> handleInternalServerError(Exception e) {
        log.error("Ошибка при получении данных пользователя: {}. Технические детали: {}",
                e.getMessage(), e, e.getClass().getSimpleName());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
}