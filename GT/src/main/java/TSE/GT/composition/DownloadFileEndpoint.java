package TSE.GT.composition;

import TSE.GT.gestion.core.moduleapi.CandidacyQueryApi;
import TSE.GT.gestion.core.moduleapi.PartyQueryApi;
import TSE.GT.platform.files.api.FileStoragePort;
import TSE.GT.platform.files.domain.*;
import TSE.GT.platform.shared.security.CurrentUser;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/files")
public class DownloadFileEndpoint {
    private final StoredFileRepository files;
    private final FileStoragePort storage;
    private final PartyQueryApi parties;
    private final CandidacyQueryApi candidacies;

    public DownloadFileEndpoint(StoredFileRepository files, FileStoragePort storage,
                                PartyQueryApi parties, CandidacyQueryApi candidacies) {
        this.files = files;
        this.storage = storage;
        this.parties = parties;
        this.candidacies = candidacies;
    }

    @GetMapping("/{id}")
    public ResponseEntity<InputStreamResource> download(@PathVariable UUID id) {
        StoredFile file = files.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("File was not found"));
        authorize(file);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .contentLength(file.sizeBytes())
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.originalName() + "\"")
                .body(new InputStreamResource(storage.download(file)));
    }

    private void authorize(StoredFile file) {
        if (file.visibility() == FileVisibility.PUBLIC && belongsToApprovedEntity(file)) {
            return;
        }
        String login = CurrentUser.loginOrNull();
        if (login == null) {
            throw new AccessDeniedException("Authentication is required to access this file");
        }
        if (CurrentUser.hasRole("ADMIN") || CurrentUser.hasRole("REVIEWER")) {
            return;
        }
        if (CurrentUser.hasRole("CITIZEN") && login.equals(file.uploadedBy())) {
            return;
        }
        throw new AccessDeniedException("You are not allowed to access this file");
    }

    private boolean belongsToApprovedEntity(StoredFile file) {
        if ("LOGO".equals(file.kind())) {
            return parties.isApprovedLogo(file.id());
        }
        if ("PHOTO".equals(file.kind())) {
            return candidacies.isApprovedPhoto(file.id());
        }
        return false;
    }
}
