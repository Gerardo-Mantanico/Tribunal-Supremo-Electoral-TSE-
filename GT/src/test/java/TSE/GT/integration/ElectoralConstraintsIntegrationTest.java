package TSE.GT.integration;

import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.gestion.domain.Election;
import TSE.GT.gestion.domain.ElectionRepository;
import TSE.GT.gestion.domain.NoSeatAvailableException;
import TSE.GT.gestion.domain.TableOccupancy;
import TSE.GT.gestion.domain.TableOccupancyRepository;
import TSE.GT.gestion.usecases.venues.seatreservations.core.ReserveSeatCommand;
import TSE.GT.gestion.usecases.venues.seatreservations.core.SeatReservationHandler;
import TSE.GT.support.Fixtures;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
    @Autowired SeatReservationHandler seats;
    @Autowired TableOccupancyRepository occupancy;
    @Autowired ElectionRepository elections;

    @Test
    void concurrentReservationsNeverExceedTableCapacity() throws Exception {
        UUID electionId = scheduledElection();
        UUID tableId = table(electionId, 3);

        AtomicInteger accepted = new AtomicInteger();
        runConcurrently(12, ignored -> {
            try {
                seats.reserve(new ReserveSeatCommand(UUID.randomUUID(), electionId, "0101"));
                accepted.incrementAndGet();
            } catch (NoSeatAvailableException expectedWhenFull) {
                // The table has no remaining capacity.
            }
        });

        assertEquals(3, accepted.get());
        assertEquals(3, occupied(tableId));
    }

    @Test
    void repeatedReservationsAndReleasesCountOnlyOnce() throws Exception {
        UUID electionId = scheduledElection();
        UUID tableId = table(electionId, 5);
        UUID reservationId = UUID.randomUUID();
        ReserveSeatCommand command = new ReserveSeatCommand(reservationId, electionId, "0101");

        runConcurrently(6, ignored -> seats.reserve(command));
        assertEquals(1, occupied(tableId));

        runConcurrently(6, ignored -> seats.release(reservationId));
        assertEquals(0, occupied(tableId));
        assertThrows(IllegalStateException.class, () -> seats.reserve(command));
        assertEquals(0, occupied(tableId));
    }

    @Test
    void reservationArrivingAfterItsReleaseTakesNoSeat() {
        UUID electionId = scheduledElection();
        UUID tableId = table(electionId, 5);
        UUID reservationId = UUID.randomUUID();

        seats.release(reservationId);

        assertThrows(IllegalStateException.class,
                () -> seats.reserve(new ReserveSeatCommand(reservationId, electionId, "0101")));
        assertEquals(0, occupied(tableId));
    }

    /** Solo puede haber una elección sin publicar, así que cada prueba parte sin ninguna. */
    private UUID scheduledElection() {
        jdbc.update("DELETE FROM elections.election");
        UUID id = UUID.randomUUID();
        var base = Fixtures.election(ElectionState.PROGRAMADA);
        elections.save(new Election(id, id.toString().substring(0, 20), "Prueba", base.partyDeadline(),
                base.candidacyDeadline(), base.registrationDeadline(), base.votingStart(), base.votingEnd(),
                ElectionState.PROGRAMADA, 0));
        return id;
    }

    private UUID table(UUID electionId, int capacity) {
        UUID tableId = UUID.randomUUID();
        occupancy.initialize(List.of(new TableOccupancy(tableId, electionId, UUID.randomUUID(), "C01", "T01",
                "01", "0101", capacity, 0)));
        return tableId;
    }

    private int occupied(UUID tableId) {
        return jdbc.queryForObject("SELECT occupied FROM venues.table_occupancy WHERE table_id = ?",
                Integer.class, tableId);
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
