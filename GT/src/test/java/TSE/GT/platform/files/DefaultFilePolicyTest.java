package TSE.GT.platform.files;

import TSE.GT.platform.files.infrastructure.DefaultFilePolicy;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DefaultFilePolicyTest {
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
    private static final byte[] PDF = {'%', 'P', 'D', 'F', '-', '1', '.', '7'};
    private final DefaultFilePolicy policy = new DefaultFilePolicy();

    @Test
    void acceptsRealFilesUpToTheirLimit() {
        assertThatCode(() -> {
            validate("LOGO", "image/png", Arrays.copyOf(PNG, 2_000_000));
            validate("PHOTO", "image/jpeg", JPEG);
            validate("PARTY_DOC", "application/pdf", Arrays.copyOf(PDF, 5_000_000));
        }).doesNotThrowAnyException();
    }

    @Test
    void rejectsContentThatDoesNotMatchTheDeclaredType() {
        assertRejected("PARTY_DOC", "application/pdf", new byte[1024]);
        assertRejected("LOGO", "image/png", PDF);
        assertRejected("LOGO", "image/jpeg", PNG);
        assertRejected("LEGAL_DOC", "application/pdf", new byte[]{'%'});
    }

    @Test
    void rejectsWrongTypesAndOversizedFiles() {
        assertRejected("LOGO", "application/pdf", PDF);
        assertRejected("LEGAL_DOC", "image/png", PNG);
        assertRejected("PHOTO", "image/png", Arrays.copyOf(PNG, 2_000_001));
        assertRejected("PARTY_DOC", "application/pdf", Arrays.copyOf(PDF, 5_000_001));
        assertRejected("OTHER", "image/png", PNG);
    }

    private void assertRejected(String kind, String contentType, byte[] content) {
        assertThatThrownBy(() -> validate(kind, contentType, content)).isInstanceOf(IllegalArgumentException.class);
    }

    private void validate(String kind, String contentType, byte[] content) {
        policy.validate(kind, contentType, content.length, content);
    }
}
