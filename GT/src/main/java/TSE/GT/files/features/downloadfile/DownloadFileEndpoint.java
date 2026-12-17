package TSE.GT.files.features.downloadfile;

import TSE.GT.files.api.FileStoragePort;
import TSE.GT.files.domain.*;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/files")
public class DownloadFileEndpoint {
    private final StoredFileRepository files;
    private final FileStoragePort storage;
    public DownloadFileEndpoint(StoredFileRepository files,FileStoragePort storage) { this.files=files; this.storage=storage; }
    @GetMapping("/{id}") public ResponseEntity<InputStreamResource> download(@PathVariable UUID id) { StoredFile file=files.findById(id).orElseThrow(); return ResponseEntity.ok().contentType(MediaType.parseMediaType(file.contentType())).contentLength(file.sizeBytes()).header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\""+file.originalName()+"\"").body(new InputStreamResource(storage.download(file))); }
}
