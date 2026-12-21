package TSE.GT.platform.files.infrastructure;

import TSE.GT.platform.files.api.FileReferenceApi;
import TSE.GT.platform.files.domain.StoredFile;
import TSE.GT.platform.files.domain.StoredFileRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class FileReferenceApiImpl implements FileReferenceApi {
    private final StoredFileRepository files;

    public FileReferenceApiImpl(StoredFileRepository files) {
        this.files = files;
    }

    @Override
    public StoredFile requireById(UUID fileId) {
        return files.findById(fileId)
                .orElseThrow(() -> new IllegalArgumentException("Referenced file was not found: " + fileId));
    }

    @Override
    public void requireOwned(UUID fileId, String kind, String owner) {
        StoredFile file = requireById(fileId);
        if (!kind.equals(file.kind())) {
            throw new IllegalArgumentException("File " + fileId + " is not of kind " + kind);
        }
        if (file.uploadedBy() != null && !file.uploadedBy().equals(owner)) {
            throw new IllegalArgumentException("File " + fileId + " does not belong to the authenticated citizen");
        }
    }
}
