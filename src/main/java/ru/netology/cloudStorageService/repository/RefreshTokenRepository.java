package ru.netology.cloudStorageService.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.netology.cloudStorageService.model.RefreshToken;
import ru.netology.cloudStorageService.model.User;

import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    Optional<RefreshToken> findByToken(String token);

    Optional<RefreshToken> findByUser(User user);
}