package TSE.GT.platform.files.api;

import TSE.GT.platform.files.domain.StoredFile;

import java.io.InputStream;

public interface FileStoragePort {
    StoredFile store(InputStream content, String originalName, String contentType, long sizeBytes,
                     String kind, String uploadedBy);

    InputStream download(StoredFile file);
}
