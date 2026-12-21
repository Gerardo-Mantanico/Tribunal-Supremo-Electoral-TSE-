package TSE.GT.platform.files.infrastructure.storage;

import TSE.GT.platform.files.domain.StoredFile;
import TSE.GT.platform.files.domain.StoredFileRepository;
import io.minio.*;
import io.minio.errors.ErrorResponseException;
import io.minio.errors.MinioException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.Base64;

@Component
@Profile("demo")
@ConditionalOnProperty(name = "files.storage.type", havingValue = "s3")
public class DemoFileObjectsRunner implements ApplicationRunner {
    private static final byte[] DEMO_PNG = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/rQAAAABJRU5ErkJggg==");

    private final MinioClient client;
    private final StoredFileRepository files;

    public DemoFileObjectsRunner(MinioClient client, StoredFileRepository files) {
        this.client = client;
        this.files = files;
    }

    @Override
    public void run(ApplicationArguments args) {
        files.findAll().forEach(this::ensureObject);
    }

    private void ensureObject(StoredFile file) {
        ensureBucket(file.bucket());
        if (objectExists(file)) {
            return;
        }

        byte[] content = contentFor(file);
        try {
            client.putObject(PutObjectArgs.builder()
                    .bucket(file.bucket())
                    .object(file.objectKey())
                    .stream(new ByteArrayInputStream(content), content.length, -1)
                    .contentType(file.contentType())
                    .build());
        } catch (Exception ex) {
            throw new IllegalStateException("Could not create demo file object " + file.id(), ex);
        }
    }

    private boolean objectExists(StoredFile file) {
        try {
            client.statObject(StatObjectArgs.builder()
                    .bucket(file.bucket())
                    .object(file.objectKey())
                    .build());
            return true;
        } catch (ErrorResponseException ex) {
            String code = ex.errorResponse().code();
            if ("NoSuchKey".equals(code) || "NoSuchObject".equals(code)) {
                return false;
            }
            throw new IllegalStateException("Could not inspect demo file object " + file.id(), ex);
        } catch (MinioException | IOException | GeneralSecurityException ex) {
            throw new IllegalStateException("Could not inspect demo file object " + file.id(), ex);
        }
    }

    private void ensureBucket(String bucket) {
        try {
            if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                client.makeBucket(MakeBucketArgs.builder().bucket(bucket).region("us-east-1").build());
            }
        } catch (MinioException | IOException | GeneralSecurityException ex) {
            throw new IllegalStateException("Could not initialize demo file bucket " + bucket, ex);
        }
    }

    private byte[] contentFor(StoredFile file) {
        byte[] source = "image/png".equals(file.contentType())
                ? DEMO_PNG : createPdf(file.originalName());
        if (source.length >= file.sizeBytes()) {
            return source;
        }
        return Arrays.copyOf(source, (int) file.sizeBytes());
    }

    private byte[] createPdf(String name) {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            document.addPage(new PDPage());
            try (PDPageContentStream stream = new PDPageContentStream(document, document.getPage(0))) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                stream.newLineAtOffset(50, 750);
                stream.showText("Demo document: " + name.replaceAll("[^\\x20-\\x7E]", "?"));
                stream.endText();
            }
            document.save(output);
            return output.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Could not generate demo PDF", ex);
        }
    }
}
