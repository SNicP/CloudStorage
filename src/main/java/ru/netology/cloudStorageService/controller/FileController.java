package ru.netology.cloudStorageService.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import ru.netology.cloudStorageService.Jwt.JwtTokenUtil;
import ru.netology.cloudStorageService.dto.RenameRequest;
import ru.netology.cloudStorageService.exception.ApiError;
import ru.netology.cloudStorageService.model.File;
import ru.netology.cloudStorageService.model.User;
import ru.netology.cloudStorageService.dto.FileDTO;
import ru.netology.cloudStorageService.service.FileService;
import ru.netology.cloudStorageService.service.UserService;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Valid
@RestController
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;
    private final UserService userService;
    private final JwtTokenUtil jwtTokenUtil;

    private User loadUserFromAuthToken(String authToken) {
        String token = authToken.startsWith("Bearer ") ? authToken.substring(7) : authToken;
        String login = jwtTokenUtil.extractUsername(token);
        return userService.findByLogin(login);
    }

    @PostMapping(value = "/file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadFile(@RequestHeader("auth-token") String authToken,
                                        @RequestParam("filename") String filename,
                                        @RequestPart("file") MultipartFile file) {
        log.info("Запрос на загрузку файла '{}', токен: {}", filename, authToken);
        try {
            if (file == null || file.isEmpty()) {
                log.warn("Пустой файл для '{}' при загрузке", filename);
                return ResponseEntity.badRequest()
                        .body(new ApiError(HttpStatus.BAD_REQUEST.value(), "Пустой файл"));
            }

            User user = loadUserFromAuthToken(authToken);
            if (user == null) {
                log.warn("Пользователь не найден при загрузке файла '{}'", filename);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ApiError(HttpStatus.UNAUTHORIZED.value(), "Пользователь не найден"));
            }

            fileService.saveFile(user, file);
            log.info("Файл '{}' успешно загружен пользователем {}", filename, user.getLogin());
            return ResponseEntity.ok().build();

        } catch (Exception e) {
            log.error("Ошибка при загрузке файла '{}': {}", filename, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiError(HttpStatus.INTERNAL_SERVER_ERROR.value(), "Ошибка загрузки файла", e.getMessage()));
        }
    }

    @GetMapping("/list")
    public ResponseEntity<?> listFiles(@RequestHeader("auth-token") String authToken,
                                       @RequestParam(defaultValue = "10") int limit) {
        log.info("Запрос на получение списка файлов, токен: {}", authToken);
        try {
            User user = loadUserFromAuthToken(authToken);
            List<FileDTO> files = fileService.listFiles(user, limit).stream()
                    .map(file -> {
                        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                        String formattedDate = file.getDateOfUpload() != null
                                ? file.getDateOfUpload().format(formatter)
                                : "";
                        return new FileDTO(
                                file.getFilename(),
                                (int) file.getFileSize(),
                                formattedDate);
                    })
                    .collect(Collectors.toList());

            if (files.isEmpty()) {
                return ResponseEntity.noContent().build();
            }

            return ResponseEntity.ok(files);

        } catch (Exception e) {
            log.error("Ошибка при получении списка файлов: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiError(HttpStatus.INTERNAL_SERVER_ERROR.value(), "Ошибка получения списка файлов", e.getMessage()));
        }
    }

    @DeleteMapping("/file")
    public ResponseEntity<?> deleteFile(@RequestHeader("auth-token") String authToken,
                                        @RequestParam("filename") String filename) {
        log.info("Запрос на удаление файла '{}', токен: {}", filename, authToken);
        try {
            User user = loadUserFromAuthToken(authToken);
            Optional<File> optionalFile = fileService.findByOwnerIdAndFilename(user.getId(), filename);
            if (optionalFile.isEmpty()) {
                log.warn("Файл '{}' не найден у пользователя {}", filename, user.getLogin());
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiError(HttpStatus.FORBIDDEN.value(), "Доступ запрещён или файл не найден"));
            }
            boolean deleted = fileService.deleteFile(user.getId(), filename);
            if (deleted) {
                log.info("Файл '{}' успешно удалён пользователем {}", filename, user.getLogin());
                return ResponseEntity.noContent().build();
            } else {
                log.warn("Не удалось удалить файл '{}' для пользователя {}", filename, user.getLogin());
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(new ApiError(HttpStatus.INTERNAL_SERVER_ERROR.value(), "Ошибка удаления файла"));
            }
        } catch (Exception e) {
            log.error("Ошибка при удалении файла '{}': {}", filename, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiError(HttpStatus.INTERNAL_SERVER_ERROR.value(), "Ошибка удаления файла", e.getMessage()));
        }
    }

    @PutMapping("/file")
    public ResponseEntity<?> renameFile(@RequestHeader("auth-token") String authToken,
                                        @RequestParam("filename") String filename,
                                        @RequestBody RenameRequest renameRequest) {
        try {
            User user = loadUserFromAuthToken(authToken);

            int dotIndex = filename.lastIndexOf('.');
            String baseName;
            String extension;
            if (dotIndex != -1) {
                baseName = filename.substring(0, dotIndex);
                extension = filename.substring(dotIndex);
            } else {
                baseName = filename;
                extension = "";
            }

            int randomDigit = (int) (Math.random() * 10);

            String newName = baseName + "_" + randomDigit + extension;
            renameRequest.setName(newName);

            log.info("Запрос на переименование файла '{}' в '{}', токен: {}", filename, newName, authToken);
            boolean renamed = fileService.renameFile(user.getId(), filename, renameRequest);
            if (renamed) {
                log.info("Файл '{}' успешно переименован в '{}'", filename, newName);
                return ResponseEntity.ok().build();
            } else {
                log.warn("Недостаточно прав или файл '{}' не найден для переименования", filename);
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ApiError(HttpStatus.FORBIDDEN.value(), "Доступ запрещен или файл не найден"));
            }
        } catch (Exception e) {
            log.error("Ошибка при переименовании файла '{}': {}", filename, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiError(HttpStatus.INTERNAL_SERVER_ERROR.value(), "Ошибка переименования файла", e.getMessage()));
        }
    }


    @GetMapping("/file")
    public ResponseEntity<?> downloadFile(@RequestHeader("auth-token") String authToken,
                                          @RequestParam("filename") String filename) {
        log.info("Запрос на скачивание файла '{}', токен: {}", filename, authToken);
        try {
            User user = loadUserFromAuthToken(authToken);
            Optional<File> fileOpt = fileService.findByOwnerIdAndFilename(user.getId(), filename);
            if (fileOpt.isEmpty()) {
                log.warn("Файл '{}' не найден у пользователя {}", filename, user.getLogin());
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiError(HttpStatus.NOT_FOUND.value(), "Файл не найден"));
            }
            File file = fileOpt.get();
            InputStreamResource resource = new InputStreamResource(fileService.getFileStream(user.getId(), file.getFilePath()));
            log.info("Файл '{}' успешно скачан пользователем {}", file.getFilename(), user.getLogin());

            String encodedFileName = URLEncoder.encode(file.getFilename(), StandardCharsets.UTF_8).replace("+", "%20");
            HttpHeaders headers = new HttpHeaders();
            headers.setContentDisposition(ContentDisposition.attachment()
                    .filename("*=UTF-8''" + encodedFileName, StandardCharsets.UTF_8)
                    .build());
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);

            return new ResponseEntity<>(resource, headers, HttpStatus.OK);
        } catch (Exception e) {
            log.error("Ошибка при скачивании файла '{}': {}", filename, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiError(HttpStatus.INTERNAL_SERVER_ERROR.value(), "Ошибка скачивания файла", e.getMessage()));
        }
    }
}
