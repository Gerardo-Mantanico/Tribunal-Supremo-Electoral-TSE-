package TSE.GT.files.infrastructure;

import TSE.GT.files.domain.FilePolicy;
import org.springframework.stereotype.Component;
import java.util.Set;

@Component
public class DefaultFilePolicy implements FilePolicy {
    private static final Set<String> TYPES=Set.of("image/png","image/jpeg","application/pdf");
    public void validate(String contentType,long sizeBytes,byte[] content) { if(contentType==null||!TYPES.contains(contentType)) throw new IllegalArgumentException("Unsupported file type"); if(sizeBytes<=0||sizeBytes>10_000_000||content==null||content.length!=sizeBytes) throw new IllegalArgumentException("Invalid file size"); }
}
