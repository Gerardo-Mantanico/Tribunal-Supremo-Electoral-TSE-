package TSE.GT.platform.files.domain;

import java.time.Instant;
import java.util.UUID;

public record StoredFile(UUID id, String bucket, String objectKey, String originalName, String contentType,
                         long sizeBytes, FileVisibility visibility, String kind, UUID ownerRef,
                         String uploadedBy, Instant createdAt) {
}
