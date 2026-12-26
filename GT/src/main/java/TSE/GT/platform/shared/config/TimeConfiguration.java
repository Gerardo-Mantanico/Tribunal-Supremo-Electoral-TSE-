package TSE.GT.platform.shared.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.net.http.HttpClient;

@Configuration(proxyBeanMethods = false)
public class TimeConfiguration {
    /** Prototipo: cada cliente fija su URL base sin alterar la de los demás. */
    @Bean
    @org.springframework.context.annotation.Scope("prototype")
    public RestClient.Builder restClientBuilder(
            @org.springframework.beans.factory.annotation.Value("${http.connect-timeout-ms:3000}") long connectTimeoutMs,
            @org.springframework.beans.factory.annotation.Value("${http.read-timeout-ms:10000}") long readTimeoutMs
    ) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofMillis(readTimeoutMs));
        return RestClient.builder().requestFactory(requestFactory);
    }
}
