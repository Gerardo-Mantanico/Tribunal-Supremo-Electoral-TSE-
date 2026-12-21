package TSE.GT.platform.files;

import TSE.GT.platform.files.domain.FileVisibility;
import TSE.GT.platform.files.domain.StoredFile;
import TSE.GT.platform.files.domain.StoredFileRepository;
import TSE.GT.platform.files.infrastructure.storage.MinioFileStorageAdapter;
import TSE.GT.platform.files.infrastructure.storage.DemoFileObjectsRunner;
import io.minio.MinioClient;
import io.minio.StatObjectArgs;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import org.springframework.boot.DefaultApplicationArguments;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@Testcontainers
class MinioFileStorageAdapterTest {
    private static final String ROOT_USER = "minioadmin";
    private static final String ROOT_PASSWORD = "minioadmin";

    @Container
    static final GenericContainer<?> MINIO = new GenericContainer<>(
            DockerImageName.parse("minio/minio:latest"))
            .withEnv("MINIO_ROOT_USER", ROOT_USER)
            .withEnv("MINIO_ROOT_PASSWORD", ROOT_PASSWORD)
            .withCommand("server /data --console-address :9001")
            .withExposedPorts(9000)
            .waitingFor(Wait.forHttp("/minio/health/ready").forPort(9000).forStatusCode(200));

    @Test
    void storesMetadataAndStreamsFileFromPrivateBucket() throws Exception {
        StoredFileRepository files = mock(StoredFileRepository.class);
        when(files.save(any(StoredFile.class))).thenAnswer(invocation -> invocation.getArgument(0));
        String endpoint = "http://" + MINIO.getHost() + ":" + MINIO.getMappedPort(9000);
        MinioClient client = MinioClient.builder()
                .endpoint(endpoint)
                .credentials(ROOT_USER, ROOT_PASSWORD)
                .region("us-east-1")
                .build();
        MinioFileStorageAdapter adapter = new MinioFileStorageAdapter(
                client, files, "electoral-files-test", "us-east-1");
        byte[] content = "private document".getBytes(java.nio.charset.StandardCharsets.UTF_8);

        StoredFile stored = adapter.store(new ByteArrayInputStream(content), "document.pdf",
                "application/pdf", content.length, "PARTY_DOC", "citizen-cui");

        assertEquals(FileVisibility.PRIVATE, stored.visibility());
        try (InputStream downloaded = adapter.download(stored)) {
            assertArrayEquals(content, downloaded.readAllBytes());
        }
        verify(files).save(argThat(file -> file.id().equals(stored.id())
                && file.bucket().equals("electoral-files-test")
                && file.visibility() == FileVisibility.PRIVATE));
    }

    @Test
    void storesImageWithPublicVisibilityMetadata() {
        StoredFileRepository files = mock(StoredFileRepository.class);
        when(files.save(any(StoredFile.class))).thenAnswer(invocation -> invocation.getArgument(0));
        MinioClient client = MinioClient.builder()
                .endpoint("http://" + MINIO.getHost() + ":" + MINIO.getMappedPort(9000))
                .credentials(ROOT_USER, ROOT_PASSWORD)
                .region("us-east-1")
                .build();
        MinioFileStorageAdapter adapter = new MinioFileStorageAdapter(
                client, files, "electoral-assets-test", "us-east-1");
        byte[] content = new byte[]{1, 2, 3};

        StoredFile stored = adapter.store(new ByteArrayInputStream(content), "logo.png",
                "image/png", content.length, "LOGO", "citizen-cui");

        assertEquals(FileVisibility.PUBLIC, stored.visibility());
        assertNotNull(stored.createdAt());
        assertTrue(stored.createdAt().isBefore(Instant.now().plusSeconds(1)));
        verify(files).save(stored);
    }

    @Test
    void createsMissingObjectsForDemoFileMetadata() throws Exception {
        MinioClient client = MinioClient.builder()
                .endpoint("http://" + MINIO.getHost() + ":" + MINIO.getMappedPort(9000))
                .credentials(ROOT_USER, ROOT_PASSWORD)
                .region("us-east-1")
                .build();
        StoredFile image = new StoredFile(java.util.UUID.randomUUID(), "demo", "demo-image",
                "demo.png", "image/png", 1024, FileVisibility.PUBLIC, "LOGO", null,
                "citizen-cui", Instant.now());
        StoredFile pdf = new StoredFile(java.util.UUID.randomUUID(), "demo", "demo-document",
                "demo.pdf", "application/pdf", 2048, FileVisibility.PRIVATE, "PARTY_DOC", null,
                "citizen-cui", Instant.now());
        StoredFileRepository files = mock(StoredFileRepository.class);
        when(files.findAll()).thenReturn(java.util.List.of(image, pdf));

        new DemoFileObjectsRunner(client, files).run(new DefaultApplicationArguments(new String[0]));

        assertEquals(1024, client.statObject(StatObjectArgs.builder()
                .bucket("demo").object("demo-image").build()).size());
        assertEquals(2048, client.statObject(StatObjectArgs.builder()
                .bucket("demo").object("demo-document").build()).size());
    }
}
