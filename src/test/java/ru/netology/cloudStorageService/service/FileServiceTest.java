package ru.netology.cloudStorageService.service;

import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;
import ru.netology.cloudStorageService.model.File;
import ru.netology.cloudStorageService.model.User;
import ru.netology.cloudStorageService.repository.FileRepository;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FileServiceTest {

    @Mock
    private FileRepository fileRepository;

    @Mock
    private MultipartFile multipartFile;

    @Mock
    private InputStream inputStream;

    @Mock
    private MinioClient minioClient;

    @InjectMocks
    private FileService fileService;

    private User testUser;

    @BeforeEach
    void setUp() throws Exception {
        ReflectionTestUtils.setField(fileService, "bucketName", "cloud-storage");

        lenient().when(multipartFile.getInputStream()).thenReturn(inputStream);
        lenient().when(multipartFile.getSize()).thenReturn(100L);
        lenient().when(multipartFile.getOriginalFilename()).thenReturn("test.txt");
        lenient().when(multipartFile.getContentType()).thenReturn("text/plain");

        lenient().when(minioClient.putObject(any(PutObjectArgs.class))).thenReturn(null);

        lenient().when(fileRepository.save(any(File.class))).thenAnswer(i -> i.getArgument(0));

        testUser = new User();
        testUser.setLogin("user1");
    }

    @Test
    void saveFile_Success() throws Exception {
        File savedFile = fileService.saveFile(testUser, multipartFile);

        assertNotNull(savedFile);
        assertEquals("test.txt", savedFile.getFilename());

        verify(fileRepository, times(1)).save(any(File.class));
        verify(minioClient, times(1)).putObject(any(PutObjectArgs.class));
    }

    @Test
    void userCanAccessFile_Owner() {
        File file = File.builder().owner(testUser).build();
        assertTrue(fileService.userCanAccessFile(testUser, file));
    }

    @Test
    void userCanAccessFile_NotOwner() {
        User otherUser = new User();
        otherUser.setLogin("user2");
        File file = File.builder().owner(testUser).build();
        assertFalse(fileService.userCanAccessFile(otherUser, file));
    }
}
