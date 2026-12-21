package TSE.GT.platform.files.infrastructure.storage;

import TSE.GT.platform.files.api.FileStoragePort;
import TSE.GT.platform.files.domain.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import java.io.*;
import java.nio.file.*;
import java.time.Instant;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "files.storage.type", havingValue = "local")
public class LocalFileStorageAdapter implements FileStoragePort {
    private final StoredFileRepository files;
    private final Path root;
    public LocalFileStorageAdapter(StoredFileRepository files,@Value("${files.storage-root:./data/files}") String root) { this.files=files; this.root=Path.of(root); }
    public StoredFile store(InputStream content,String originalName,String contentType,long sizeBytes,String kind,String uploadedBy) {
        try { UUID id=UUID.randomUUID(); String bucket="default"; String key=id.toString(); Path path=root.resolve(bucket).resolve(key); Files.createDirectories(path.getParent()); Files.copy(content,path,StandardCopyOption.REPLACE_EXISTING); FileVisibility visibility=("LOGO".equals(kind)||"PHOTO".equals(kind))?FileVisibility.PUBLIC:FileVisibility.PRIVATE; return files.save(new StoredFile(id,bucket,key,originalName,contentType,sizeBytes,visibility,kind,null,uploadedBy,Instant.now())); }
        catch (IOException ex) { throw new UncheckedIOException("Could not store file",ex); }
    }
    public InputStream download(StoredFile file) { try { return Files.newInputStream(root.resolve(file.bucket()).resolve(file.objectKey())); } catch(IOException ex) { throw new UncheckedIOException("Could not read file",ex); } }
}
