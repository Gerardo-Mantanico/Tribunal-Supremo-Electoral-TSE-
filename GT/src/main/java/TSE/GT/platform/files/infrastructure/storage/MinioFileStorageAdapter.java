package TSE.GT.platform.files.infrastructure.storage;

import TSE.GT.platform.files.api.FileStoragePort;
import TSE.GT.platform.files.domain.FileVisibility;
import TSE.GT.platform.files.domain.StoredFile;
import TSE.GT.platform.files.domain.StoredFileRepository;
import io.minio.*;
import io.minio.errors.MinioException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "files.storage.type", havingValue = "s3")
public class MinioFileStorageAdapter implements FileStoragePort {
    private final MinioClient client;
    private final StoredFileRepository files;
    private final String bucket;
    private final String region;

    public MinioFileStorageAdapter(
            MinioClient client,
            StoredFileRepository files,
            @Value("${files.storage.bucket}") String bucket,
            @Value("${files.storage.region:us-east-1}") String region) {
        this.client = client;
        this.files = files;
        this.bucket = bucket;
        this.region = region;
    }

    @Override
    public StoredFile store(InputStream content, String originalName, String contentType,
                            long sizeBytes, String kind, String uploadedBy) {
        UUID id = UUID.randomUUID();
        String objectKey = id.toString();
        try {
            ensureBucket();
            client.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectKey)
                    .stream(content, sizeBytes, -1)
                    .contentType(contentType)
                    .build());
        } catch (Exception ex) {
            throw new IllegalStateException("Could not upload file to object storage", ex);
        }

        FileVisibility visibility = ("LOGO".equals(kind) || "PHOTO".equals(kind))
                ? FileVisibility.PUBLIC : FileVisibility.PRIVATE;
        StoredFile stored = new StoredFile(id, bucket, objectKey, originalName, contentType,
                sizeBytes, visibility, kind, null, uploadedBy, Instant.now());
        try {
            return files.save(stored);
        } catch (RuntimeException ex) {
            try {
                client.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(objectKey).build());
            } catch (Exception cleanupFailure) {
                ex.addSuppressed(cleanupFailure);
            }
            throw ex;
        }
    }

    @Override
    public InputStream download(StoredFile file) {
        try {
            return client.getObject(GetObjectArgs.builder()
                    .bucket(file.bucket())
                    .object(file.objectKey())
                    .build());
        } catch (Exception ex) {
            throw new IllegalStateException("Could not download file from object storage", ex);
        }
    }

    private synchronized void ensureBucket() {
        try {
            boolean exists = client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
            if (!exists) {
                client.makeBucket(MakeBucketArgs.builder().bucket(bucket).region(region).build());
            }
        } catch (MinioException | IOException | GeneralSecurityException ex) {
            throw new IllegalStateException("Could not initialize object storage bucket", ex);
        }
    }
}
