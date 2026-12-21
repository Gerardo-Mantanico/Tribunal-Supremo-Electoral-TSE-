package TSE.GT.platform.files.features.uploadfile;

import TSE.GT.platform.files.api.FileStoragePort;
import TSE.GT.platform.files.domain.FilePolicy;
import TSE.GT.platform.files.domain.StoredFile;
import TSE.GT.platform.shared.security.CurrentUser;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.util.Set;

@RestController
@RequestMapping("/files")
public class UploadFileEndpoint {
    private static final Set<String> KINDS = Set.of("LOGO", "PHOTO", "PARTY_DOC", "LEGAL_DOC");
    private final FileStoragePort storage;
    private final FilePolicy policy;

    public UploadFileEndpoint(FileStoragePort storage, FilePolicy policy) {
        this.storage = storage;
        this.policy = policy;
    }

    @PostMapping
    @PreAuthorize("hasRole('CITIZEN')")
    public ResponseEntity<UploadFileResponse> upload(@RequestParam("kind") String kind,
                                             @RequestParam("file") MultipartFile file) throws IOException {
        String normalized = kind == null ? "" : kind.trim().toUpperCase();
        if (!KINDS.contains(normalized)) {
            throw new IllegalArgumentException("Unsupported file kind: " + kind);
        }
        byte[] content = file.getBytes();
        policy.validate(normalized, file.getContentType(), file.getSize(), content);
        StoredFile stored = storage.store(new ByteArrayInputStream(content), file.getOriginalFilename(),
                file.getContentType(), file.getSize(), normalized, CurrentUser.requireCitizenCui());
        return ResponseEntity.created(URI.create("/files/" + stored.id())).body(UploadFileResponse.from(stored));
    }
}
