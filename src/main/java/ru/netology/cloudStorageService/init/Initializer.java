package ru.netology.cloudStorageService.init;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import ru.netology.cloudStorageService.model.User;
import ru.netology.cloudStorageService.repository.UserRepository;

@Component
public class Initializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public Initializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) throws Exception {
        String login = "user2@example.com";
        String password = "password22";
        if (userRepository.findByLogin(login).isEmpty()) {
            User user = User.builder()
                    .login(login)
                    .passwordHash(passwordEncoder.encode(password))
                    .build();
            userRepository.save(user);
            System.out.println("Создан тестовый пользователь с логином: " + login + " и паролем: " + password);
        }
    }
}