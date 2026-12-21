package TSE.GT.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Pruebas de API (§12): validaciones, errores en Problem Details y casos 401/403. */
@Testcontainers
@SpringBootTest(properties = "files.storage.type=local")
@AutoConfigureMockMvc
class ApiSecurityAndValidationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17");

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired MockMvc mvc;

    private static final String ANY_ID = UUID.randomUUID().toString();
    private static final String CENTER_JSON = """
            {"code":"C99","name":"Centro","address":"Dir","departmentCode":"01","municipalityCode":"0101"}""";

    private static final String PARTY_JSON = """
            {"name":"Partido","acronym":"P","phone":"12345678",
             "logoFileId":"%s","documentFileId":"%s"}""".formatted(ANY_ID, ANY_ID);

    @Test
    void protectedEndpointsRequireAuthentication() throws Exception {
        mvc.perform(get("/elections/{id}/occupancy", ANY_ID))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));
        mvc.perform(get("/candidacies").param("electionId", ANY_ID)).andExpect(status().isUnauthorized());
        mvc.perform(get("/parties").param("electionId", ANY_ID)).andExpect(status().isUnauthorized());
        mvc.perform(delete("/tables/{id}", ANY_ID)).andExpect(status().isUnauthorized());
    }

    @Test
    void invalidBearerTokenIsRejected() throws Exception {
        mvc.perform(get("/notifications").header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rolesAreEnforcedPerResource() throws Exception {
        mvc.perform(get("/elections/{id}/occupancy", ANY_ID).with(user("2000000000001").roles("CITIZEN")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        mvc.perform(put("/centers/{id}", ANY_ID).with(user("revisor").roles("REVIEWER"))
                        .contentType(MediaType.APPLICATION_JSON).content(CENTER_JSON))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/tables/{id}", ANY_ID).with(user("2000000000001").roles("CITIZEN")))
                .andExpect(status().isForbidden());
        mvc.perform(put("/parties/{id}", ANY_ID).with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(PARTY_JSON))
                .andExpect(status().isForbidden());
        mvc.perform(post("/elections/{id}/schedule", ANY_ID).with(user("revisor").roles("REVIEWER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/notifications").with(user("2000000000001").roles("CITIZEN")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/territories/sync").with(user("2000000000001").roles("CITIZEN")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/territories/sync")).andExpect(status().isUnauthorized());
    }

    @Test
    void invalidPayloadsReturnValidationProblems() throws Exception {
        mvc.perform(post("/elections/{id}/centers", ANY_ID).with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(put("/tables/{id}", ANY_ID).with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"T1\",\"capacity\":0}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/elections/{id}/occupancy", ANY_ID).param("level", "PAIS")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void territorialCatalogsArePublicAndServedFromTheLocalCopy() throws Exception {
        mvc.perform(get("/public/territories/departments")).andExpect(status().isOk());
        mvc.perform(get("/public/territories/municipalities").param("departmentCode", "01"))
                .andExpect(status().isOk());
    }

    @Test
    void missingResourcesReturnNotFound() throws Exception {
        mvc.perform(get("/parties/{id}", ANY_ID).with(user("revisor").roles("REVIEWER")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        mvc.perform(delete("/centers/{id}", ANY_ID).with(user("admin").roles("ADMIN")))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidCredentialsReturnUnauthorized() throws Exception {
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"nadie\",\"password\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void businessErrorsFromRepositoryAdaptersAreNotInternalErrors() throws Exception {
        // ElectionResultRepositoryAdapter es @Repository: Spring envuelve sus excepciones de negocio.
        mvc.perform(get("/public/elections/{id}/results/preliminary", ANY_ID))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        mvc.perform(get("/public/elections/{id}/results/final", ANY_ID).accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    void onlyTheAdministratorCreatesElections() throws Exception {
        String election = """
                {"code":"X","name":"X","partyDeadline":"2099-01-01T00:00:00Z","candidacyDeadline":"2099-02-01T00:00:00Z",
                 "registrationDeadline":"2099-03-01T00:00:00Z","votingStart":"2099-04-01T00:00:00Z",
                 "votingEnd":"2099-04-01T10:00:00Z"}""";
        for (String role : new String[]{"CITIZEN", "REVIEWER"}) {
            mvc.perform(post("/elections").with(user("2000000000001").roles(role))
                            .contentType(MediaType.APPLICATION_JSON).content(election))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void clientMistakesAreReportedAsClientErrors() throws Exception {
        mvc.perform(get("/public/elections/{id}/participation", "no-es-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.traceId").exists());
        mvc.perform(get("/parties").with(user("admin").roles("ADMIN")))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/public/no-existe"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(delete("/public/elections/{id}/participation", ANY_ID))
                .andExpect(status().isMethodNotAllowed());
        mvc.perform(post("/auth/login").contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType());
    }
}
