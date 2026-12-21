package TSE.GT.integration;

import TSE.GT.electorado.core.moduleapi.CitizenRegistry;
import TSE.GT.electorado.core.moduleapi.ElectionRegistrationPort;
import TSE.GT.electorado.core.moduleapi.IdentityQueryApi;
import TSE.GT.electorado.core.exception.RegistrationCapacityExceededException;
import TSE.GT.electorado.core.port.out.TableSlotRepository;
import TSE.GT.electorado.core.port.out.VoterRegistrationRepository;
import TSE.GT.electorado.domain.CitizenEligibilityPolicy;
import TSE.GT.electorado.usecases.registration.registervoter.core.RegisterVoterCommand;
import TSE.GT.electorado.usecases.registration.registervoter.core.RegisterVoterHandler;
import TSE.GT.gestion.core.moduleapi.BallotApi;
import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.platform.notifications.api.NotificationApi;
import TSE.GT.support.Fixtures;
import TSE.GT.voting.domain.BallotRepository;
import TSE.GT.voting.domain.ParticipationRepository;
import TSE.GT.voting.usecases.castvote.core.CastVoteCommand;
import TSE.GT.voting.usecases.castvote.core.CastVoteHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@Testcontainers
@SpringBootTest(properties = "files.storage.type=local")
class ElectoralConstraintsIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17");

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager transactionManager;
    @Autowired TableSlotRepository slots;
    @Autowired VoterRegistrationRepository registrations;
    @Autowired ParticipationRepository participations;
    @Autowired BallotRepository ballots;

    @Test
    void concurrentRegistrationsNeverExceedTableCapacity() throws Exception {
        UUID electionId = UUID.randomUUID();
        UUID tableId = UUID.randomUUID();
        UUID centerId = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO registration.table_slot
                    (table_id, election_id, center_id, center_code, table_code,
                     department_code, municipality_code, capacity, occupied)
                VALUES (?, ?, ?, 'C01', 'T01', '01', '0101', 3, 0)
                """, tableId, electionId, centerId);

        ElectionRegistrationPort electionApi = mock(ElectionRegistrationPort.class);
        when(electionApi.requireRegistrationContext(electionId)).thenReturn(
                new ElectionRegistrationPort.RegistrationContext(true,
                        Instant.parse("2026-10-31T23:59:59Z"), Instant.parse("2026-11-15T12:00:00Z")));
        CitizenRegistry citizenRegistry = mock(CitizenRegistry.class);
        when(citizenRegistry.findByCui(anyString())).thenAnswer(invocation ->
                java.util.Optional.of(new CitizenRegistry.Citizen(
                        invocation.getArgument(0), LocalDate.of(1990, 1, 1), true)));
        IdentityQueryApi identities = mock(IdentityQueryApi.class);
        when(identities.findByCui(anyString())).thenReturn(java.util.Optional.empty());
        NotificationApi notifications = mock(NotificationApi.class);
        Clock clock = Fixtures.clock("2026-10-20T12:00:00Z");
        RegisterVoterHandler handler = new RegisterVoterHandler(registrations, slots, electionApi,
                citizenRegistry, identities, notifications, clock, new CitizenEligibilityPolicy());

        int requests = 12;
        AtomicInteger accepted = new AtomicInteger();
        runConcurrently(requests, index -> {
            String cui = "9000000000" + "%03d".formatted(index);
            try {
                new TransactionTemplate(transactionManager).execute(status ->
                        handler.execute(new RegisterVoterCommand(electionId, cui, "01", "0101")));
                accepted.incrementAndGet();
            } catch (RegistrationCapacityExceededException expectedWhenFull) {
                // The table has no remaining capacity.
            }
        });

        assertEquals(3, accepted.get());
        assertEquals(3, jdbc.queryForObject(
                "SELECT occupied FROM registration.table_slot WHERE table_id = ?", Integer.class, tableId));
        assertEquals(3, jdbc.queryForObject(
                "SELECT count(*) FROM registration.voter_registration WHERE election_id = ?",
                Integer.class, electionId));
    }

    @Test
    void concurrentVotesAcceptOnlyOneParticipationAndBallot() throws Exception {
        UUID electionId = UUID.randomUUID();
        UUID tableId = UUID.randomUUID();
        String cui = "9000000000001";
        ElectionQueryApi elections = mock(ElectionQueryApi.class);
        when(elections.requireById(electionId)).thenReturn(Fixtures.electionSnapshot(ElectionState.ABIERTA));
        var registrationApi = mock(TSE.GT.electorado.core.moduleapi.RegistrationQueryApi.class);
        when(registrationApi.findAssignment(cui, electionId)).thenReturn(
                new TSE.GT.electorado.core.moduleapi.RegistrationQueryApi.Assignment(
                        tableId, UUID.randomUUID(), "0101"));
        UUID presidentialId = UUID.randomUUID();
        UUID mayorId = UUID.randomUUID();
        BallotApi ballotApi = mock(BallotApi.class);
        when(ballotApi.ballotFor(electionId, "0101")).thenReturn(List.of(
                new BallotApi.BallotEntry(presidentialId, Position.PRESIDENCIA, null,
                        "Candidate", "Party", "PTY", UUID.randomUUID()),
                new BallotApi.BallotEntry(mayorId, Position.ALCALDIA, "0101",
                        "Mayor", "Party", "PTY", UUID.randomUUID())));
        CastVoteHandler handler = new CastVoteHandler(participations, ballots, elections,
                registrationApi, ballotApi, Fixtures.clock("2026-11-15T14:00:00Z"));
        CastVoteCommand command = new CastVoteCommand(List.of(
                new CastVoteCommand.Selection(Position.PRESIDENCIA, presidentialId, false),
                new CastVoteCommand.Selection(Position.ALCALDIA, mayorId, false)));

        AtomicInteger accepted = new AtomicInteger();
        runConcurrently(8, ignored -> {
            try {
                new TransactionTemplate(transactionManager).execute(status ->
                        handler.execute(electionId, cui, command));
                accepted.incrementAndGet();
            } catch (org.springframework.dao.DataIntegrityViolationException
                     | IllegalStateException duplicateParticipation) {
                // The composite participation key allows only one transaction to commit.
            }
        });

        assertEquals(1, accepted.get());
        assertEquals(1, jdbc.queryForObject(
                "SELECT count(*) FROM voting.participation WHERE election_id = ? AND citizen_cui = ?",
                Integer.class, electionId, cui));
        assertEquals(1, jdbc.queryForObject(
                "SELECT count(*) FROM voting.ballot WHERE election_id = ?", Integer.class, electionId));
        assertEquals(2, jdbc.queryForObject("""
                SELECT count(*) FROM voting.selection s
                JOIN voting.ballot b ON b.id = s.ballot_id
                WHERE b.election_id = ?
                """, Integer.class, electionId));
    }

    @Test
    void databaseRejectsDuplicateActivePartyNameIgnoringCaseAndPadding() {
        UUID electionId = UUID.randomUUID();
        insertParty(UUID.randomUUID(), electionId, "Demo Party", "DPA");
        org.springframework.dao.DataIntegrityViolationException duplicate = org.junit.jupiter.api.Assertions
                .assertThrows(org.springframework.dao.DataIntegrityViolationException.class,
                        () -> insertParty(UUID.randomUUID(), electionId, " demo party ", "DPB"));
        org.junit.jupiter.api.Assertions.assertNotNull(duplicate);
        assertEquals(1, jdbc.queryForObject(
                "SELECT count(*) FROM parties.party WHERE election_id = ?", Integer.class, electionId));
    }

    private void insertParty(UUID id, UUID electionId, String name, String acronym) {
        jdbc.update("""
                INSERT INTO parties.party
                    (id, election_id, name, acronym, phone, logo_file_id, document_file_id,
                     representative_cui, status, version, created_at)
                VALUES (?, ?, ?, ?, '12345678', ?, ?, ?, 'PENDIENTE', 0, now())
                """, id, electionId, name, acronym, UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID().toString().replace("-", "").substring(0, 13));
    }

    private void runConcurrently(int taskCount, ConcurrentTask task) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(taskCount);
        CountDownLatch ready = new CountDownLatch(taskCount);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new java.util.ArrayList<>();
        try {
            for (int i = 0; i < taskCount; i++) {
                int index = i;
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    task.run(index);
                    return null;
                }));
            }
            if (!ready.await(10, TimeUnit.SECONDS)) {
                throw new AssertionError("Workers did not become ready");
            }
            start.countDown();
            for (Future<?> future : futures) {
                future.get(30, TimeUnit.SECONDS);
            }
        } finally {
            executor.shutdownNow();
        }
    }

    @FunctionalInterface
    private interface ConcurrentTask {
        void run(int index) throws Exception;
    }
}
