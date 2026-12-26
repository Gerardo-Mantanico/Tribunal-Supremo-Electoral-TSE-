package TSE.votacion.integration;

import TSE.votacion.platform.messaging.MessagingTopology;
import TSE.votacion.platform.shared.testing.TestClock;
import TSE.votacion.support.FakeRoll;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Votación con PostgreSQL y RabbitMQ reales; empadronamiento es un servidor HTTP que falla a voluntad. */
@Testcontainers
@ActiveProfiles("demo")
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
@SpringBootTest(properties = {"messaging.outbox.enabled=true", "messaging.outbox.poll-ms=300",
        "spring.rabbitmq.listener.simple.auto-startup=true",
        "spring.rabbitmq.listener.simple.retry.initial-interval=20",
        "spring.rabbitmq.listener.simple.retry.max-retries=2", "clients.roll.read-timeout=400ms",
        "resilience.retry-initial-wait=20ms", "resilience.open-duration=60s"})
class VotingFlowIntegrationTest {
    private static final UUID DEMO = UUID.fromString("70000000-0000-0000-0000-000000000001");
    private static final Instant VOTING_TIME = Instant.parse("2028-01-16T15:00:00Z");
    private static final String PRESIDENT = "20000000-0000-0000-0000-000000000021";
    private static final String MAYOR = "30000000-0000-0000-0000-000000000021";
    private static final FakeRoll ROLL = new FakeRoll();

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17");
    @Container
    static final RabbitMQContainer RABBIT =
            new RabbitMQContainer(DockerImageName.parse("rabbitmq:4-management"));

    @DynamicPropertySource
    static void infrastructure(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.rabbitmq.host", RABBIT::getHost);
        registry.add("spring.rabbitmq.port", RABBIT::getAmqpPort);
        registry.add("spring.cloud.discovery.client.simple.instances.empadronamiento-service[0].uri", ROLL::url);
    }

    @TestConfiguration
    static class ProbeQueue {
        @Bean
        Declarables probe() {
            return MessagingTopology.consumerQueue("prueba.sonda", "resultados.definitivos-publicados");
        }
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcClient jdbc;
    @Autowired RabbitTemplate rabbit;
    @Autowired TestClock clock;
    @Autowired CircuitBreakerRegistry circuits;
    @Autowired TransactionTemplate transaction;

    /** Cada prueba usa su propia elección, así que ninguna depende de otra. */
    private final UUID election = UUID.randomUUID();

    @AfterAll
    static void stopRoll() {
        ROLL.close();
    }

    @BeforeEach
    void healthySystem() {
        ROLL.reset();
        clock.setInstant(VOTING_TIME);
        circuits.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
    }

    @Test
    void completeElectionFromSchedulingToFinalResults(CapturedOutput output) throws Exception {
        schedule();
        await(() -> state().equals("PROGRAMADA"));
        vote("2000000000101").andExpect(status().isConflict());
        register("2000000000101");
        register("2000000000102");
        open();
        await(() -> state().equals("ABIERTA") && voters() == 2);

        mvc.perform(get("/elections/{id}/ballot", election).with(user("2000000000101").roles("CITIZEN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.municipalityCode").value("0101"))
                .andExpect(jsonPath("$.entries.length()").value(3));
        vote("2000000000101").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VOTO_RECIBIDO"))
                .andExpect(jsonPath("$.length()").value(2));
        vote("2000000000101").andExpect(status().isConflict());
        assertThat(ROLL.calls()).isZero();

        mvc.perform(get("/public/elections/{id}/participation", election)).andExpect(status().isOk())
                .andExpect(jsonPath("$.registered").value(2)).andExpect(jsonPath("$.acceptedBallots").value(1))
                .andExpect(jsonPath("$.participationPercentage").value(50.0));

        publish("preliminary").andExpect(status().isConflict());
        close();
        await(() -> state().equals("CERRADA"));
        vote("2000000000102").andExpect(status().isConflict());
        results("preliminary").andExpect(status().isConflict());
        publish("final").andExpect(status().isConflict());
        publish("preliminary").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PRELIMINAR"));
        results("preliminary").andExpect(status().isOk());
        results("final").andExpect(status().isConflict());

        publish("final").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DEFINITIVO"));
        results("final").andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.scope=='NACIONAL' && @.candidacyId=='" + PRESIDENT + "')].votes").value(1));
        results("preliminary").andExpect(status().isConflict());
        mvc.perform(get("/public/elections/{id}/results/final", election).accept(MediaType.APPLICATION_PDF))
                .andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF));
        publish("final").andExpect(status().isConflict());

        Message event = rabbit.receive("prueba.sonda", 10_000);
        assertThat(event).isNotNull();
        assertThat(new String(event.getBody(), StandardCharsets.UTF_8))
                .contains("ResultadosDefinitivosPublicados", election.toString(), "publishedAt");
        assertThat(rabbit.receive("prueba.sonda", 500)).isNull();
        assertThat(output.getAll()).doesNotContain(PRESIDENT, MAYOR);
    }

    @Test
    void duplicatedEventIsAppliedOnlyOnce() throws Exception {
        String scheduled = envelope("EleccionProgramada", scheduledData());
        send("eleccion.programada", scheduled);
        send("eleccion.programada", scheduled);
        schedule();
        String opened = envelope("EleccionAbierta", openedData());
        send("eleccion.abierta", opened);
        send("eleccion.abierta", opened);
        open();
        await(() -> state().equals("ABIERTA"));
        String registration = envelope("EmpadronamientoConfirmado", registrationData("2000000000103"));
        send("empadronamiento.confirmado", registration);
        send("empadronamiento.confirmado", registration);
        await(() -> voters() == 1);
        vote("2000000000103").andExpect(status().isOk());
        close();
        close();
        await(() -> state().equals("CERRADA"));
        send("eleccion.abierta", opened);

        // Un evento posterior de otra elección demuestra que la cola terminó con los anteriores.
        UUID marker = UUID.randomUUID();
        send("eleccion.programada", envelope("EleccionProgramada", scheduledData(marker)));
        await(() -> state(marker).equals("PROGRAMADA"));
        assertThat(state()).isEqualTo("CERRADA");
        assertThat(voters()).isEqualTo(1);
        assertThat(count("replica.ballot_entry")).isEqualTo(4);
        assertThat(jdbc.sql("""
                select votes from results.result_line where election_id = :id and scope = 'NACIONAL'
                and candidacy_id = cast(:candidacy as uuid)""").param("id", election).param("candidacy", PRESIDENT)
                .query(Integer.class).single()).isEqualTo(1);
        assertThat(rabbit.receive("votacion.elecciones.dlq", 200)).isNull();
    }

    @Test
    void skippedTransitionEndsInTheDeadLetterQueue() {
        schedule();
        close();

        Message dead = rabbit.receive("votacion.elecciones.dlq", 10_000);
        assertThat(dead).isNotNull();
        assertThat(new String(dead.getBody(), StandardCharsets.UTF_8)).contains(election.toString());
        assertThat(state()).isEqualTo("PROGRAMADA");
        assertThat(count("results.election_result")).isZero();
    }

    @Test
    void simultaneousVotesOfTheSameCitizenCountOnce() throws Exception {
        openElectionWith("2000000000104");
        CountDownLatch start = new CountDownLatch(1);
        List<CompletableFuture<Integer>> attempts = IntStream.range(0, 8)
                .mapToObj(i -> CompletableFuture.supplyAsync(() -> {
                    awaitLatch(start);
                    return voteStatus("2000000000104");
                }, Thread::startVirtualThread)).toList();
        start.countDown();

        assertThat(attempts.stream().map(CompletableFuture::join)).containsOnlyOnce(200)
                .allMatch(status -> status == 200 || status == 409);
        assertThat(count("voting.participation")).isEqualTo(1);
        assertThat(count("voting.ballot")).isEqualTo(1);
    }

    @Test
    void everyVoteAcceptedDuringTheCloseIsTallied() throws Exception {
        String[] citizens = IntStream.range(0, 40).mapToObj(i -> "20000000002%02d".formatted(i)).toArray(String[]::new);
        openElectionWith(citizens);
        AtomicInteger accepted = new AtomicInteger();
        CountDownLatch halfway = new CountDownLatch(15);
        List<CompletableFuture<Void>> votes = java.util.Arrays.stream(citizens)
                .map(cui -> CompletableFuture.runAsync(() -> {
                    int status = voteStatus(cui);
                    assertThat(status).isIn(200, 409);
                    if (status == 200) {
                        accepted.incrementAndGet();
                    }
                    halfway.countDown();
                }, Thread::startVirtualThread)).toList();
        awaitLatch(halfway);
        close();
        votes.forEach(CompletableFuture::join);
        await(() -> state().equals("CERRADA"));

        assertThat(count("voting.ballot")).isEqualTo(accepted.get());
        assertThat(count("voting.participation")).isEqualTo(accepted.get());
        assertThat(talliedBallots()).isEqualTo(accepted.get());
    }

    @Test
    void closeWaitsForAVoteInProgress() throws Exception {
        openElectionWith("2000000000105");
        CountDownLatch locked = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        CompletableFuture<Void> voteInProgress = CompletableFuture.runAsync(() ->
                transaction.executeWithoutResult(status -> {
                    jdbc.sql("select id from replica.election where id = :id for share").param("id", election)
                            .query(UUID.class).single();
                    locked.countDown();
                    awaitLatch(release);
                }));
        awaitLatch(locked);
        close();
        await(() -> jdbc.sql("select count(*) from pg_stat_activity where wait_event_type = 'Lock'")
                .query(Integer.class).single() > 0);
        assertThat(state()).isEqualTo("ABIERTA");

        release.countDown();
        voteInProgress.join();
        await(() -> state().equals("CERRADA"));
        assertThat(voteStatus("2000000000105")).isEqualTo(409);
        assertThat(talliedBallots()).isZero();
    }

    @Test
    void lateRegistrationIsRepairedOverHttp() throws Exception {
        openElectionWith();
        ROLL.mode = FakeRoll.Mode.FOUND;

        vote("2000000000106").andExpect(status().isOk());

        assertThat(ROLL.calls()).isEqualTo(1);
        assertThat(ROLL.lastAuthorization).startsWith("Bearer ");
        assertThat(ROLL.lastTraceId).isNotBlank();
        assertThat(voters()).isEqualTo(1);
        register("2000000000106");
        register("2000000000107");
        await(() -> voters() == 2);
    }

    @Test
    void unknownCitizenCannotVoteAndIsNotRetried() throws Exception {
        openElectionWith();

        vote("2000000000108").andExpect(status().isBadRequest());
        assertThat(ROLL.calls()).isEqualTo(1);

        ROLL.mode = FakeRoll.Mode.FORBIDDEN;
        vote("2000000000108").andExpect(status().isServiceUnavailable());
        assertThat(ROLL.calls()).isEqualTo(2);
    }

    @Test
    void slowRollAnswersGatewayTimeout() throws Exception {
        openElectionWith();
        ROLL.mode = FakeRoll.Mode.SLOW;

        vote("2000000000109").andExpect(status().isGatewayTimeout())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
        assertThat(ROLL.calls()).isEqualTo(3);
        assertThat(count("voting.participation")).isZero();
    }

    @Test
    void openCircuitStopsCallingButReplicatedVotersStillVote() throws Exception {
        openElectionWith("2000000000110");
        ROLL.mode = FakeRoll.Mode.UNAVAILABLE;
        vote("2000000000111").andExpect(status().isServiceUnavailable());
        vote("2000000000111").andExpect(status().isServiceUnavailable());
        assertThat(circuits.circuitBreaker("empadronamiento-padron").getState())
                .isEqualTo(CircuitBreaker.State.OPEN);
        int callsBefore = ROLL.calls();

        vote("2000000000111").andExpect(status().isServiceUnavailable())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        assertThat(ROLL.calls()).isEqualTo(callsBefore);
        vote("2000000000110").andExpect(status().isOk());
        mvc.perform(get("/actuator/circuits").with(user("admin").roles("ADMIN"))).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("empadronamiento-padron")));
    }

    @Test
    void invalidBallotsAreRejectedWithoutSpendingTheVote() throws Exception {
        openElectionWith("2000000000112");
        castVote("2000000000112", """
                {"selections":[{"position":"PRESIDENCIA","candidacyId":"%s","blank":false}]}""".formatted(PRESIDENT))
                .andExpect(status().isBadRequest());
        castVote("2000000000112", """
                {"selections":[{"position":"PRESIDENCIA","candidacyId":null,"blank":true},
                 {"position":"ALCALDIA","candidacyId":"30000000-0000-0000-0000-000000000023","blank":false}]}""")
                .andExpect(status().isBadRequest());
        castVote("2000000000112", "{\"selections\":[]}").andExpect(status().isBadRequest());
        assertThat(count("voting.participation")).isZero();
        vote("2000000000112").andExpect(status().isOk());
    }

    @Test
    void eachRouteAdmitsOnlyItsRole() throws Exception {
        String vote = "/elections/" + election + "/vote";
        mvc.perform(post(vote)).andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(post(vote).header("Authorization", "Bearer roto")).andExpect(status().isUnauthorized());
        mvc.perform(post(vote).with(user("admin").roles("ADMIN")).contentType(MediaType.APPLICATION_JSON)
                .content(ballot())).andExpect(status().isForbidden());
        mvc.perform(post(vote).header("Authorization", "Bearer " + serviceToken())
                .contentType(MediaType.APPLICATION_JSON).content(ballot())).andExpect(status().isForbidden());
        mvc.perform(post("/elections/{id}/results/final/publish", election)).andExpect(status().isUnauthorized());
        mvc.perform(post("/elections/{id}/results/final/publish", election).with(user("r").roles("REVIEWER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/elections/{id}/ballot", election).with(user("r").roles("REVIEWER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/internal/x").with(user("admin").roles("ADMIN"))).andExpect(status().isForbidden());
        results("final").andExpect(status().isNotFound());
    }

    @Test
    void demoDataIsCoherent() throws Exception {
        mvc.perform(get("/public/elections/{id}/results/final", DEMO)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(36));
        mvc.perform(get("/public/elections/{id}/participation", DEMO)).andExpect(status().isOk())
                .andExpect(jsonPath("$.registered").value(50)).andExpect(jsonPath("$.acceptedBallots").value(30));
        mvc.perform(get("/public/elections/{id}/participation?level=DEPARTAMENTAL&code=01", DEMO))
                .andExpect(jsonPath("$.registered").value(35)).andExpect(jsonPath("$.acceptedBallots").value(21));
        assertThat(jdbc.sql("""
                select count(*) from voting.selection s join voting.ballot b on b.id = s.ballot_id
                where s.candidacy_id is not null and not exists (select 1 from replica.ballot_entry e
                  where e.election_id = b.election_id and e.candidacy_id = s.candidacy_id
                    and (e.municipality_code is null or e.municipality_code = b.municipality_code))""")
                .query(Integer.class).single()).isZero();
        assertThat(jdbc.sql("""
                select count(*) from voting.participation p where p.election_id = :id and not exists (
                  select 1 from replica.voter v where v.election_id = p.election_id
                    and v.citizen_cui = p.citizen_cui and v.table_id = p.table_id)""").param("id", DEMO)
                .query(Integer.class).single()).isZero();
    }

    @Test
    void schemaCannotLinkACitizenWithTheirBallot() {
        assertThat(columns("ballot")).containsExactlyInAnyOrder("id", "election_id", "municipality_code");
        assertThat(columns("selection")).containsExactlyInAnyOrder("ballot_id", "position", "candidacy_id", "blank");
        assertThat(columns("participation"))
                .containsExactlyInAnyOrder("election_id", "citizen_cui", "table_id", "voted_on");
        assertThat(jdbc.sql("""
                select data_type from information_schema.columns
                where table_schema = 'voting' and column_name = 'voted_on'""").query(String.class).single())
                .isEqualTo("date");
        // Ninguna tabla del servicio contiene a la vez un ciudadano y una papeleta o candidatura.
        assertThat(jdbc.sql("""
                select table_schema || '.' || table_name from information_schema.columns
                where table_schema not in ('pg_catalog', 'information_schema')
                group by table_schema, table_name
                having bool_or(column_name like '%cui%')
                   and bool_or(column_name in ('ballot_id', 'candidacy_id'))""").query(String.class).list()).isEmpty();
    }

    // --- Apoyo -----------------------------------------------------------------------------------------------

    private void openElectionWith(String... citizens) {
        schedule();
        open();
        for (String cui : citizens) {
            register(cui);
        }
        await(() -> state().equals("ABIERTA") && voters() == citizens.length);
    }

    private void schedule() {
        send("eleccion.programada", envelope("EleccionProgramada", scheduledData()));
    }

    private void open() {
        send("eleccion.abierta", envelope("EleccionAbierta", openedData()));
    }

    private void close() {
        send("eleccion.cerrada", envelope("EleccionCerrada",
                "{\"electionId\":\"%s\",\"closedAt\":\"2028-01-16T22:00:00Z\"}".formatted(election)));
    }

    private void register(String cui) {
        send("empadronamiento.confirmado", envelope("EmpadronamientoConfirmado", registrationData(cui)));
    }

    private String openedData() {
        return "{\"electionId\":\"%s\",\"openedAt\":\"2028-01-16T12:00:00Z\"}".formatted(election);
    }

    private String scheduledData() {
        return scheduledData(election);
    }

    private static String scheduledData(UUID id) {
        return """
                {"electionId":"%s","code":"PRUEBA","name":"Elección de prueba",
                 "registrationDeadline":"2027-12-31T23:59:59Z","votingStart":"2028-01-16T12:00:00Z",
                 "votingEnd":"2028-01-16T22:00:00Z",
                 "municipalities":[{"code":"0101","departmentCode":"01"},{"code":"0201","departmentCode":"02"}],
                 "ballot":[%s,%s,%s,%s]}""".formatted(id, entry(PRESIDENT, "PRESIDENCIA", "null"),
                entry("20000000-0000-0000-0000-000000000022", "PRESIDENCIA", "null"),
                entry(MAYOR, "ALCALDIA", "\"0101\""),
                entry("30000000-0000-0000-0000-000000000023", "ALCALDIA", "\"0201\""));
    }

    private static String entry(String candidacy, String position, String municipality) {
        return """
                {"candidacyId":"%s","position":"%s","municipalityCode":%s,"candidateName":"Candidatura",
                 "partyName":"Partido Alianza Demo","partyAcronym":"PAD","photoFileId":null}"""
                .formatted(candidacy, position, municipality);
    }

    private String registrationData(String cui) {
        return """
                {"registrationId":"%s","electionId":"%s","electionName":"Elección de prueba","citizenCui":"%s",
                 "email":"persona@demo.gt","tableId":"50000000-0000-0000-0000-000000000001","tableCode":"T01",
                 "centerId":"60000000-0000-0000-0000-000000000001","centerCode":"C01","departmentCode":"01",
                 "municipalityCode":"0101","registeredAt":"2027-10-20T12:00:00Z"}"""
                .formatted(UUID.randomUUID(), election, cui);
    }

    private static String envelope(String type, String data) {
        return """
                {"eventId":"%s","type":"%s","version":1,"occurredAt":"2028-01-16T12:00:00Z","producer":"prueba",
                 "data":%s}""".formatted(UUID.randomUUID(), type, data);
    }

    /** Espera la confirmación del broker, como el outbox: sin ella, dos canales podrían invertir el orden. */
    private void send(String routingKey, String body) {
        CorrelationData correlation = new CorrelationData();
        rabbit.send(MessagingTopology.EXCHANGE, routingKey, MessageBuilder.withBody(
                body.getBytes(StandardCharsets.UTF_8)).setContentType("application/json").build(), correlation);
        assertThat(correlation.getFuture().orTimeout(10, TimeUnit.SECONDS).join().ack()).isTrue();
    }

    private ResultActions vote(String cui) throws Exception {
        return castVote(cui, ballot());
    }

    private int voteStatus(String cui) {
        try {
            return vote(cui).andReturn().getResponse().getStatus();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private ResultActions castVote(String cui, String body) throws Exception {
        return mvc.perform(post("/elections/{id}/vote", election).with(user(cui).roles("CITIZEN"))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String ballot() {
        return """
                {"selections":[{"position":"PRESIDENCIA","candidacyId":"%s","blank":false},
                 {"position":"ALCALDIA","candidacyId":"%s","blank":false}]}""".formatted(PRESIDENT, MAYOR);
    }

    private ResultActions publish(String kind) throws Exception {
        return mvc.perform(post("/elections/{id}/results/" + kind + "/publish", election)
                .with(user("admin").roles("ADMIN")));
    }

    private ResultActions results(String kind) throws Exception {
        return mvc.perform(get("/public/elections/{id}/results/" + kind, election)
                .accept(MediaType.APPLICATION_JSON));
    }

    private static String serviceToken() {
        Instant now = Instant.now();
        return Jwts.builder().subject("empadronamiento-service").claim("role", "SERVICE")
                .audience().add("votacion-service").and()
                .issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(60)))
                .signWith(Keys.hmacShaKeyFor("service-secret-for-tests-with-32-bytes-or-more"
                        .getBytes(StandardCharsets.UTF_8))).compact();
    }

    private String state() {
        return state(election);
    }

    private String state(UUID id) {
        return jdbc.sql("select state from replica.election where id = :id").param("id", id)
                .query(String.class).optional().orElse("");
    }

    private long voters() {
        return count("replica.voter");
    }

    private int talliedBallots() {
        return jdbc.sql("""
                        select max(total_ballots) from results.result_line
                        where election_id = :id and scope = 'NACIONAL'""").param("id", election)
                .query(Integer.class).single();
    }

    private long count(String table) {
        return jdbc.sql("select count(*) from " + table + " where election_id = :id").param("id", election)
                .query(Long.class).single();
    }

    private List<String> columns(String table) {
        return jdbc.sql("""
                        select column_name from information_schema.columns
                        where table_schema = 'voting' and table_name = :table""").param("table", table)
                .query(String.class).list();
    }

    private static void awaitLatch(CountDownLatch latch) {
        try {
            assertThat(latch.await(20, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static void await(BooleanSupplier condition) {
        Instant limit = Instant.now().plus(Duration.ofSeconds(20));
        while (!condition.getAsBoolean()) {
            assertThat(Instant.now()).as("condición no cumplida a tiempo").isBefore(limit);
            try {
                Thread.sleep(50);
            } catch (InterruptedException ex) {
                throw new IllegalStateException(ex);
            }
        }
    }
}
