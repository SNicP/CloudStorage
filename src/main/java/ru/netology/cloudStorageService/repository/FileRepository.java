package ru.netology.cloudStorageService.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.netology.cloudStorageService.model.File;

import java.util.List;
import java.util.Optional;

@Repository
public interface FileRepository extends JpaRepository<File, Long> {

    List<File> findAllByOwnerLogin(String login);

    Optional<File> findByOwnerIdAndFilename(Long userId, String oldFilename);
}
