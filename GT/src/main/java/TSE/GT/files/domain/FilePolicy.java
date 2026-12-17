package TSE.GT.files.domain;

public interface FilePolicy {
    void validate(String contentType, long sizeBytes, byte[] content);
}
