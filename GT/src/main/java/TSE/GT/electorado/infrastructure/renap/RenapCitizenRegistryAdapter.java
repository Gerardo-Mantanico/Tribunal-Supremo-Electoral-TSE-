package TSE.GT.electorado.infrastructure.renap;

import TSE.GT.electorado.core.moduleapi.CitizenRegistry;
import TSE.GT.electorado.core.moduleapi.RenapException;
import TSE.GT.electorado.core.port.out.TerritoryCatalogSource;
import TSE.GT.electorado.domain.Department;
import TSE.GT.electorado.domain.Municipality;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Component
@ConditionalOnProperty(name = "demo.renap.mode", havingValue = "real", matchIfMissing = true)
public class RenapCitizenRegistryAdapter implements CitizenRegistry, TerritoryCatalogSource {
    private final RestClient client;
    private final RestClient tokenClient;
    private final String clientId;
    private final String clientSecret;
    private final String scope;
    private Token cachedToken;

    public RenapCitizenRegistryAdapter(
            RestClient.Builder builder,
            @Value("${renap.base-url}") String baseUrl,
            @Value("${renap.token-url}") String tokenUrl,
            @Value("${renap.client-id}") String clientId,
            @Value("${renap.client-secret}") String clientSecret,
            @Value("${renap.scope}") String scope
    ) {
        this.client = builder.baseUrl(baseUrl).build();
        this.tokenClient = builder.baseUrl(tokenUrl).build();
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.scope = scope;
    }

    @Override
    public Optional<Citizen> findByCui(String cui) {
        CitizenResponse response = client.get()
                .uri("/citizens/{cui}", cui)
                .headers(headers -> headers.setBearerAuth(accessToken()))
                .retrieve()
                .onStatus(HttpStatusCode::isError, (request, result) -> {
                    if (result.getStatusCode().value() != 404) {
                        throw new RenapException(result.getStatusCode().value(),
                                "RENAP no pudo consultar el CUI (HTTP "
                                        + result.getStatusCode().value() + ")");
                    }
                    // A missing citizen is represented as an empty result.
                })
                .body(CitizenResponse.class);

        return Optional.ofNullable(response)
                .map(value -> new Citizen(value.cui(), value.birthDate(), Boolean.TRUE.equals(value.enabled()),
                        value.departmentCode(), value.municipalityCode()));
    }

    @Override
    public Optional<Municipality> municipality(String code) {
        return Optional.ofNullable(fetch("/municipalities/{code}", code, RemoteMunicipality.class))
                .map(m -> new Municipality(m.code(), m.name(), m.departmentCode()));
    }

    @Override
    public Optional<Department> department(String code) {
        return Optional.ofNullable(fetch("/departments/{code}", code, RemoteDepartment.class))
                .map(d -> new Department(d.code(), d.name()));
    }

    /** GET /departments: catálogo completo, sin paginar. */
    @Override
    public List<Department> departments() {
        RemoteDepartment[] body = fetchList("/departments", RemoteDepartment[].class);
        return java.util.Arrays.stream(body).map(d -> new Department(d.code(), d.name())).toList();
    }

    /** GET /municipalities: catálogo completo, sin paginar. */
    @Override
    public List<Municipality> municipalities() {
        RemoteMunicipality[] body = fetchList("/municipalities", RemoteMunicipality[].class);
        return java.util.Arrays.stream(body)
                .map(m -> new Municipality(m.code(), m.name(), m.departmentCode())).toList();
    }

    private <T> T fetchList(String path, Class<T> type) {
        T body = client.get()
                .uri(path)
                .headers(headers -> headers.setBearerAuth(accessToken()))
                .retrieve()
                .onStatus(HttpStatusCode::isError, (request, result) -> {
                    throw new RenapException(result.getStatusCode().value(),
                            "RENAP no pudo entregar el catálogo territorial (HTTP "
                                    + result.getStatusCode().value() + ")");
                })
                .body(type);
        if (body == null) {
            throw new RenapException(502, "RENAP devolvió un catálogo territorial vacío");
        }
        return body;
    }

    private <T> T fetch(String path, String code, Class<T> type) {
        return client.get()
                .uri(path, code)
                .headers(headers -> headers.setBearerAuth(accessToken()))
                .retrieve()
                .onStatus(HttpStatusCode::isError, (request, result) -> {
                    if (result.getStatusCode().value() != 404) {
                        throw new RenapException(result.getStatusCode().value(),
                                "RENAP no pudo consultar el catálogo territorial (HTTP "
                                        + result.getStatusCode().value() + ")");
                    }
                })
                .body(type);
    }

    private record RemoteMunicipality(String code, String name, String departmentCode) {
    }

    private record RemoteDepartment(String code, String name) {
    }

    private synchronized String accessToken() {
        if (cachedToken != null && cachedToken.expiresAt().isAfter(Instant.now().plusSeconds(60))) {
            return cachedToken.value();
        }
        if (clientId.isBlank() || clientSecret.isBlank()) {
            throw new IllegalStateException("RENAP_CLIENT_ID and RENAP_CLIENT_SECRET are required");
        }

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("scope", scope);

        TokenResponse response = tokenClient.post()
                .headers(headers -> headers.setBasicAuth(clientId, clientSecret))
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (request, result) -> {
                    throw new RenapException(result.getStatusCode().value(),
                            "RENAP rechazó las credenciales de integración o el scope solicitado");
                })
                .body(TokenResponse.class);
        if (response == null || response.accessToken() == null || response.accessToken().isBlank()) {
            throw new IllegalStateException("RENAP did not return an access token");
        }
        cachedToken = new Token(response.accessToken(), Instant.now().plusSeconds(Math.max(60, response.expiresIn())));
        return cachedToken.value();
    }

    private record Token(String value, Instant expiresAt) {
    }

    private record TokenResponse(
            @JsonProperty("access_token") String accessToken,
            @JsonProperty("expires_in") long expiresIn
    ) {
    }

    private record CitizenResponse(String cui, LocalDate birthDate, Boolean enabled,
                                   String departmentCode, String municipalityCode) {
    }
}
