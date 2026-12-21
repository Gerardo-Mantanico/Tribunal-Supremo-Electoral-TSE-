package TSE.GT.platform.files.infrastructure;

import TSE.GT.platform.files.domain.FilePolicy;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Set;

@Component
public class DefaultFilePolicy implements FilePolicy {
    private static final Set<String> IMAGE_TYPES = Set.of("image/png", "image/jpeg");
    private static final Set<String> PDF_TYPES = Set.of("application/pdf");
    private static final Set<String> IMAGE_KINDS = Set.of("LOGO", "PHOTO");
    private static final Set<String> PDF_KINDS = Set.of("PARTY_DOC", "LEGAL_DOC");
    // El Content-Type lo declara el cliente: se comprueba también la firma real del archivo.
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
    private static final byte[] JPEG_SIGNATURE = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PDF_SIGNATURE = {'%', 'P', 'D', 'F', '-'};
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
            if (!startsWith(content, "image/png".equals(contentType) ? PNG_SIGNATURE : JPEG_SIGNATURE)) {
                throw new IllegalArgumentException("The file content is not a valid " + contentType);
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
            if (!startsWith(content, PDF_SIGNATURE)) {
                throw new IllegalArgumentException("The file content is not a valid PDF");
            }
            if (sizeBytes > PDF_MAX_BYTES) {
                throw new IllegalArgumentException("Documents must not exceed 5 MB");
            }
            return;
        }
        throw new IllegalArgumentException("Unsupported file kind: " + kind);
    }

    private static boolean startsWith(byte[] content, byte[] signature) {
        return content.length >= signature.length
                && Arrays.equals(content, 0, signature.length, signature, 0, signature.length);
    }
}
