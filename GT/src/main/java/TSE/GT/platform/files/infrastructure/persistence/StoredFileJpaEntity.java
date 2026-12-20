package TSE.GT.platform.files.infrastructure.persistence;

import TSE.GT.platform.files.domain.*;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="stored_file", schema="files", uniqueConstraints=@UniqueConstraint(columnNames={"bucket","object_key"}))
public class StoredFileJpaEntity {
    @Id private UUID id;
    @Column(nullable=false, length=60) private String bucket;
    @Column(name="object_key", nullable=false, length=250) private String objectKey;
    @Column(name="original_name", nullable=false, length=200) private String originalName;
    @Column(name="content_type", nullable=false, length=60) private String contentType;
    @Column(name="size_bytes", nullable=false) private long sizeBytes;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=8) private FileVisibility visibility;
    @Column(length=10) private String kind;
    @Column(name="owner_ref") private UUID ownerRef;
    @Column(name="uploaded_by", nullable=false, length=40) private String uploadedBy;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    protected StoredFileJpaEntity() { }
    private StoredFileJpaEntity(StoredFile f) { id=f.id(); bucket=f.bucket(); objectKey=f.objectKey(); originalName=f.originalName(); contentType=f.contentType(); sizeBytes=f.sizeBytes(); visibility=f.visibility(); kind=f.kind(); ownerRef=f.ownerRef(); uploadedBy=f.uploadedBy(); createdAt=f.createdAt(); }
    static StoredFileJpaEntity fromDomain(StoredFile f) { return new StoredFileJpaEntity(f); }
    StoredFile toDomain() { return new StoredFile(id,bucket,objectKey,originalName,contentType,sizeBytes,visibility,kind,ownerRef,uploadedBy,createdAt); }
}
