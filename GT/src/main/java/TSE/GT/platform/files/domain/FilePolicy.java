package TSE.GT.platform.files.domain;

public interface FilePolicy {
    void validate(String kind, String contentType, long sizeBytes, byte[] content);
}
