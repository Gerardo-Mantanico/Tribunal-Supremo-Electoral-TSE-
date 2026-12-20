package TSE.GT.platform.files.infrastructure;

import TSE.GT.platform.files.domain.FilePolicy;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class DefaultFilePolicy implements FilePolicy {
    private static final Set<String> IMAGE_TYPES = Set.of("image/png", "image/jpeg");
    private static final Set<String> PDF_TYPES = Set.of("application/pdf");
    private static final Set<String> IMAGE_KINDS = Set.of("LOGO", "PHOTO");
    private static final Set<String> PDF_KINDS = Set.of("PARTY_DOC", "LEGAL_DOC");
    private static final long IMAGE_MAX_BYTES = 2_000_000L;
    private static final long PDF_MAX_BYTES = 5_000_000L;

    @Override
    public void validate(String kind, String contentType, long sizeBytes, byte[] content) {
        if (content == null || sizeBytes <= 0 || content.length != sizeBytes) {
            throw new IllegalArgumentException("Invalid file size");
        }
        if (IMAGE_KINDS.contains(kind)) {
            if (contentType == null || !IMAGE_TYPES.contains(contentType)) {
                throw new IllegalArgumentException("Images must be PNG or JPEG");
            }
            if (sizeBytes > IMAGE_MAX_BYTES) {
                throw new IllegalArgumentException("Images must not exceed 2 MB");
            }
            return;
        }
        if (PDF_KINDS.contains(kind)) {
            if (contentType == null || !PDF_TYPES.contains(contentType)) {
                throw new IllegalArgumentException("Documents must be PDF");
            }
            if (sizeBytes > PDF_MAX_BYTES) {
                throw new IllegalArgumentException("Documents must not exceed 5 MB");
            }
            return;
        }
        throw new IllegalArgumentException("Unsupported file kind: " + kind);
    }
}
