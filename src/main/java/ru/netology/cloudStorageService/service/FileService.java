package ru.netology.cloudStorageService.service;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import ru.netology.cloudStorageService.model.File;
import ru.netology.cloudStorageService.model.User;
import ru.netology.cloudStorageService.repository.FileRepository;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class FileService {

    private static final Logger log = LoggerFactory.getLogger(FileService.class);

    private final FileRepository fileRepository;
    private final MinioClient minioClient;

    @Value("${minio.bucket-name}")
    private String bucketName;

    public FileService(FileRepository fileRepository, MinioClient minioClient) {
        this.fileRepository = fileRepository;
        this.minioClient = minioClient;

        log.info("Инициализация FileService завершена");
    }

    public List<File> getFilesByUserLogin(String login) {
        log.debug("Запрос списка файлов для пользователя с логином: {}", login);
        return fileRepository.findAllByOwnerLogin(login);
    }

    public Optional<File> findByOwnerIdAndFilename(Long ownerId, String filename) {
        log.debug("Запрос файла для пользователя ownerId {} и именем {}: ", ownerId, filename);
        return fileRepository.findByOwnerIdAndFilename(ownerId, filename);
    }

    public InputStream getFileStream(Long userId, String objectName) throws Exception {
        log.debug("Запрос потока файла для пользователя {}: {}", userId, objectName);

        return minioClient.getObject(
                io.minio.GetObjectArgs.builder()
                        .bucket(bucketName)
                        .object(objectName)
                        .build()
        );
    }

    public boolean deleteFile(Long userId, String fileName) throws Exception {
        Optional<File> optionalFile = fileRepository.findByOwnerIdAndFilename(userId, fileName);
        if (optionalFile.isEmpty()) {
            log.warn("Файл с ID пользователя {} и именем {} не найден", userId, fileName);
            return false;
        }

        File file = optionalFile.get();
        if (!file.getOwner().getId().equals(userId)) {
            log.warn("Пользователь с ID {} не имеет прав на удаление файла: {}", userId, file.getFilename());
            return false;
        }

        minioClient.removeObject(
                io.minio.RemoveObjectArgs.builder()
                        .bucket(bucketName)
                        .object(file.getFilePath())
                        .build()
        );

        fileRepository.delete(file);
        return true;
    }

    public boolean renameFile(Long userId, String oldFilename, ru.netology.cloudStorageService.dto.RenameRequest renameRequest) throws Exception {
        Optional<File> optionalFile = fileRepository.findByOwnerIdAndFilename(userId, oldFilename);
        if (optionalFile.isEmpty()) {
            log.warn("Файл {} не найден для пользователя с ID: {}", oldFilename, userId);
            return false;
        }

        File file = optionalFile.get();
        String newFilename = renameRequest.getName();
        if (newFilename == null || newFilename.isBlank()) {
            throw new IllegalArgumentException("Новое имя файла не может быть пустым");
        }

        String newObjectName = System.currentTimeMillis() + "_" + newFilename.replaceAll("\\s+", "_");

        minioClient.copyObject(
                io.minio.CopyObjectArgs.builder()
                        .bucket(bucketName)
                        .object(newObjectName)
                        .source(io.minio.CopySource.builder()
                                .bucket(bucketName)
                                .object(file.getFilePath())
                                .build())
                        .build()
        );

        minioClient.removeObject(
                io.minio.RemoveObjectArgs.builder()
                        .bucket(bucketName)
                        .object(file.getFilePath())
                        .build()
        );

        file.setFilename(newFilename);
        file.setFilePath(newObjectName);
        fileRepository.save(file);
        return true;
    }

    public File saveFile(User owner, MultipartFile multipartFile) throws Exception {
        String originalFilename = multipartFile.getOriginalFilename();
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new IllegalArgumentException("Имя файла не может быть пустым");
        }

        log.debug("Начало загрузки файла: {}", originalFilename);

        boolean bucketExists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
        if (!bucketExists) {
            log.info("Бакет {} не существует, создаем...", bucketName);
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
            log.info("Бакет {} создан", bucketName);
        }

        String objectName = System.currentTimeMillis() + "_" + originalFilename.replaceAll("\\s+", "_");

        try (InputStream inputStream = multipartFile.getInputStream()) {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .stream(inputStream, multipartFile.getSize(), -1)
                            .contentType(multipartFile.getContentType())
                            .build()
            );

            log.info("Файл успешно загружен в MinIO: {}", objectName);

            File fileEntity = File.builder()
                    .owner(owner)
                    .filename(originalFilename)
                    .filePath(objectName)
                    .contentType(multipartFile.getContentType() != null ?
                            multipartFile.getContentType() : "application/octet-stream")
                    .fileSize(multipartFile.getSize())
                    .dateOfUpload(LocalDateTime.now())
                    .build();

            log.info("Создана сущность файла: fileName={}, filePath={}, contentType={}, size={}, owner={}",
                    fileEntity.getFilename(), fileEntity.getFilePath(),
                    fileEntity.getContentType(), fileEntity.getFileSize(),
                    fileEntity.getOwner() != null ? fileEntity.getOwner().getLogin() : "null");

            return fileRepository.save(fileEntity);
        } catch (Exception e) {
            log.error("Ошибка при сохранении файла: {}. Ошибка: {}", originalFilename, e.getMessage());
            throw e;
        }
    }

    public List<File> listFiles(User user, int limit) {
        List<File> allFiles = fileRepository.findAllByOwnerLogin(user.getLogin());

        if (limit > 0 && allFiles.size() > limit) {
            return allFiles.subList(0, limit);
        }
        return allFiles;
    }

    public boolean userCanAccessFile(User user, File file) {
        return file.getOwner() != null && file.getOwner().getLogin().equals(user.getLogin());
    }

}
