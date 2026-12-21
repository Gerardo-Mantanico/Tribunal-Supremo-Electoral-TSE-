package TSE.GT.platform.files.features.uploadfile;

import TSE.GT.platform.files.domain.FileVisibility;
import TSE.GT.platform.files.domain.StoredFile;

import java.time.Instant;
import java.util.UUID;

public record UploadFileResponse(
        UUID id, String originalName, String contentType, long sizeBytes, FileVisibility visibility,
        String kind, String uploadedBy, Instant createdAt
) {
    public static UploadFileResponse from(StoredFile file) {
        return new UploadFileResponse(
                file.id(), file.originalName(), file.contentType(), file.sizeBytes(), file.visibility(),
                file.kind(), file.uploadedBy(), file.createdAt());
    }
}
