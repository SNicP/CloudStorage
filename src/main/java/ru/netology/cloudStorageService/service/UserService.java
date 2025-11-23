package ru.netology.cloudStorageService.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import ru.netology.cloudStorageService.exception.UserNotFoundException;
import ru.netology.cloudStorageService.model.User;
import ru.netology.cloudStorageService.repository.UserRepository;

import java.util.List;
import java.util.Optional;

@Service
public class UserService implements UserDetailsService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        log.info("Инициализация UserService завершена");
    }

    public boolean validateUser(String login, String rawPassword) {
        log.trace("Попытка валидации пользователя: {}", login);

        Optional<User> userOptional = userRepository.findByLogin(login);
        if (userOptional.isEmpty()) {
            log.warn("Пользователь не найден при валидации: {}", login);
            return false;
        }

        User user = userOptional.get();
        boolean isValid = passwordEncoder.matches(rawPassword, user.getPasswordHash());
        log.debug("Результат валидации для пользователя {}: {}", login, isValid);
        return isValid;
    }

    public Optional<User> findById(Long id) {
        log.trace("Поиск пользователя по Id: {}", id);
        Optional<User> user = userRepository.findById(id);
        if (user.isPresent()) {
            log.debug("Пользователь найден: {}", id);
        } else {
            log.debug("Пользователь не найден: {}", id);
        }
        return user;
    }

    public User findByLogin(String login) {
        log.trace("Поиск пользователя по логину: {}", login);
        return userRepository.findByLogin(login)
                .orElseThrow(() -> new UserNotFoundException("Пользователь не найден: " + login));
    }

    public List<User> findAll() {
        log.debug("Запрос списка всех пользователей");
        List<User> users = userRepository.findAll();
        log.trace("Получен список пользователей размером: {}", users.size());
        return users;
    }

    public User saveUser(User user) {
        log.debug("Попытка сохранения пользователя: {}", user.getLogin());

        try {
            user.setPasswordHash(passwordEncoder.encode(user.getPasswordHash()));
            User savedUser = userRepository.save(user);
            log.info("Пользователь успешно сохранён: {}", savedUser.getLogin());
            return savedUser;
        } catch (Exception e) {
            log.error("Ошибка при сохранении пользователя: {}. Ошибка: {}",
                    user.getLogin(), e.getMessage());
            throw e;
        }
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByLogin(username)
                .orElseThrow(() -> new UsernameNotFoundException("Пользователь не найден: " + username));

        List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_USER")); // или ваши роли

        return new org.springframework.security.core.userdetails.User(
                user.getLogin(),
                user.getPasswordHash(),
                authorities
        );
    }
}