package ru.netology.cloudStorageService;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import ru.netology.cloudStorageService.exception.UserNotFoundException;
import ru.netology.cloudStorageService.model.User;
import ru.netology.cloudStorageService.service.FileService;
import ru.netology.cloudStorageService.service.UserService;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest
@ContextConfiguration(initializers = CloudStorageIntegrationTest.Initializer.class)
public class CloudStorageIntegrationTest {

    @Container
    public static PostgreSQLContainer<?> postgreSQLContainer = new PostgreSQLContainer<>("postgres:15")
            .withDatabaseName("testdb")
            .withUsername("test")
            .withPassword("test")
            .withInitScript("init-schema.sql");

    @Container
    public static GenericContainer<?> redisContainer = new GenericContainer<>(DockerImageName.parse("redis:7.0.8"))
            .withExposedPorts(6379);

    @Container
    public static GenericContainer<?> minioContainer = new GenericContainer<>("minio/minio")
            .withExposedPorts(9000)
            .withEnv("MINIO_ROOT_USER", "minioadmin")
            .withEnv("MINIO_ROOT_PASSWORD", "minioadmin")
            .withCommand("server /data");

    private static MinioClient minioClient;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgreSQLContainer::getJdbcUrl);
        registry.add("spring.datasource.username", postgreSQLContainer::getUsername);
        registry.add("spring.datasource.password", postgreSQLContainer::getPassword);

        registry.add("spring.redis.host", redisContainer::getHost);
        registry.add("spring.redis.port", () -> redisContainer.getMappedPort(6379));

        registry.add("minio.url", () -> "http://" + minioContainer.getHost() + ":" + minioContainer.getMappedPort(9000));
        registry.add("minio.access-key", () -> "minioadmin");
        registry.add("minio.secret-key", () -> "minioadmin");
        registry.add("minio.bucket-name", () -> "cloud-storage");

        registry.add("spring.jpa.properties.hibernate.default_schema", () -> "netology");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "update");
    }

    @BeforeAll
    static void setupMinioBucket() throws Exception {
        String minioEndpoint = "http://" + minioContainer.getHost() + ":" + minioContainer.getMappedPort(9000);
        minioClient = MinioClient.builder()
                .endpoint(minioEndpoint)
                .credentials("minioadmin", "minioadmin")
                .build();

        boolean bucketExists = minioClient.bucketExists(BucketExistsArgs.builder().bucket("cloud-storage").build());
        if (!bucketExists) {
            minioClient.makeBucket(MakeBucketArgs.builder().bucket("cloud-storage").build());
        }
    }

    @Autowired
    private FileService fileService;

    @Autowired
    private UserService userService;

    @Test
    void testSaveFile() throws Exception {
        User user;
        try {
            user = userService.findByLogin("testuser");
        } catch (UserNotFoundException e) {
            User newUser = new User();
            newUser.setLogin("testuser");
            newUser.setPasswordHash("password");
            user = userService.saveUser(newUser);
        }

        MockMultipartFile multipartFile = new MockMultipartFile(
                "file",
                "test.txt",
                "text/plain",
                "Hello, Testcontainers".getBytes()
        );

        var savedFile = fileService.saveFile(user, multipartFile);

        assertThat(savedFile).isNotNull();
        assertThat(savedFile.getFilename()).isEqualTo("test.txt");
    }

    public static class Initializer implements org.springframework.context.ApplicationContextInitializer<org.springframework.context.ConfigurableApplicationContext> {
        @Override
        public void initialize(org.springframework.context.ConfigurableApplicationContext context) {
            org.springframework.boot.test.util.TestPropertyValues.of(
                    "spring.datasource.url=" + postgreSQLContainer.getJdbcUrl(),
                    "spring.datasource.username=" + postgreSQLContainer.getUsername(),
                    "spring.datasource.password=" + postgreSQLContainer.getPassword(),
                    "spring.redis.host=" + redisContainer.getHost(),
                    "spring.redis.port=" + redisContainer.getMappedPort(6379),
                    "minio.url=http://" + minioContainer.getHost() + ":" + minioContainer.getMappedPort(9000),
                    "minio.access-key=minioadmin",
                    "minio.secret-key=minioadmin",
                    "minio.bucket-name=cloud-storage",
                    "spring.jpa.properties.hibernate.default_schema=netology",
                    "spring.jpa.hibernate.ddl-auto=update"
            ).applyTo(context.getEnvironment());
        }
    }
}
