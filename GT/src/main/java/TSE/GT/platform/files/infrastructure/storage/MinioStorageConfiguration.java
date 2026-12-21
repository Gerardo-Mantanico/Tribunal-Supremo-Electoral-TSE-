package TSE.GT.platform.files.infrastructure.storage;

import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "files.storage.type", havingValue = "s3")
public class MinioStorageConfiguration {
    @Bean
    MinioClient minioClient(@Value("${files.storage.endpoint}") String endpoint,
                            @Value("${files.storage.access-key}") String accessKey,
                            @Value("${files.storage.secret-key}") String secretKey,
                            @Value("${files.storage.region:us-east-1}") String region) {
        return MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .region(region)
                .build();
    }
}
