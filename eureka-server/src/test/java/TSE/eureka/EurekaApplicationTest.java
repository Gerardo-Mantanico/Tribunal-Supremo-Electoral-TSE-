package TSE.eureka;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class EurekaApplicationTest {
    @LocalServerPort int port;

    @Test
    void isHealthyAndRegistersServices() throws Exception {
        assertThat(send("GET", "/actuator/health", null).statusCode()).isEqualTo(200);

        String instance = """
                {"instance":{"instanceId":"prueba-1","app":"SERVICIO-PRUEBA","hostName":"127.0.0.1",
                 "ipAddr":"127.0.0.1","vipAddress":"servicio-prueba","status":"UP","port":{"$":9999,"@enabled":"true"},
                 "dataCenterInfo":{"@class":"com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo",
                 "name":"MyOwn"}}}""";
        assertThat(send("POST", "/eureka/apps/SERVICIO-PRUEBA", instance).statusCode()).isEqualTo(204);
        assertThat(send("GET", "/eureka/apps/SERVICIO-PRUEBA", null).body()).contains("prueba-1");
    }

    private HttpResponse<String> send(String method, String path, String body) throws Exception {
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                    .header("Content-Type", "application/json").header("Accept", "application/json")
                    .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
        }
    }
}
