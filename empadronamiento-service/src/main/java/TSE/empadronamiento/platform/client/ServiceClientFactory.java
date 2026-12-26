package TSE.empadronamiento.platform.client;

import TSE.empadronamiento.platform.shared.trace.TraceContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

/** Clientes HTTP hacia otro servicio: nombre lógico, credencial de servicio, traza y tiempos límite. */
@Component
public class ServiceClientFactory {
    private final RestClient.Builder builder;
    private final ServiceTokens tokens;
    private final String basePath;
    private final Duration connectTimeout;

    public ServiceClientFactory(@LoadBalanced RestClient.Builder builder, ServiceTokens tokens,
                                @Value("${clients.base-path:/api/v1}") String basePath,
                                @Value("${clients.connect-timeout:1s}") Duration connectTimeout) {
        this.builder = builder;
        this.tokens = tokens;
        this.basePath = basePath;
        this.connectTimeout = connectTimeout;
    }

    public RestClient clientFor(String service, Duration readTimeout) {
        JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(connectTimeout).build());
        requests.setReadTimeout(readTimeout);
        return builder.clone()
                .requestFactory(requests)
                .baseUrl("http://" + service + basePath)
                .requestInterceptor((request, body, execution) -> {
                    request.getHeaders().setBearerAuth(tokens.issueFor(service));
                    request.getHeaders().set(TraceContext.HEADER, TraceContext.currentOrNew());
                    return execution.execute(request, body);
                })
                .build();
    }
}
