package TSE.GT.domain;

import org.junit.jupiter.api.Test;
import TSE.GT.gestion.domain.Candidacy;
import TSE.GT.gestion.domain.CandidacyReview;
import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.gestion.domain.Election;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.electorado.domain.Account;
import TSE.GT.electorado.domain.Role;
import TSE.GT.gestion.domain.Party;
import TSE.GT.gestion.domain.PartyReview;
import TSE.GT.gestion.domain.CandidateEligibilityPolicy;
import TSE.GT.gestion.domain.NoSeatAvailableException;
import TSE.GT.gestion.domain.SeatReservation;
import TSE.GT.gestion.domain.TableOccupancy;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DomainModelTest {
    private static final Instant NOW = Instant.parse("2026-10-20T12:00:00Z");

    @Test
    void electionAcceptsValidDeadlinesAndRejectsInvalidOnes() {
        Election election = TSE.GT.support.Fixtures.election(ElectionState.CONFIGURACION);
        assertEquals(ElectionState.CONFIGURACION, election.state());

        assertThrows(IllegalArgumentException.class, () -> new Election(UUID.randomUUID(), "X", "X",
                null, NOW, NOW, NOW, NOW, ElectionState.CONFIGURACION, 0));
        assertThrows(IllegalArgumentException.class, () -> new Election(UUID.randomUUID(), "X", "X",
                NOW.plusSeconds(10), NOW, NOW, NOW, NOW, ElectionState.CONFIGURACION, 0));
    }

    @Test
    void electionOwnsLifecycleTransitionsAndDateChanges() {
        Election configured = TSE.GT.support.Fixtures.election(ElectionState.CONFIGURACION);
        Election scheduled = configured.schedule(configured.candidacyDeadline());
        Election opened = scheduled.open(scheduled.votingStart());
        Election closed = opened.close(opened.votingEnd());
        Election published = closed.publish();

        assertEquals(ElectionState.PROGRAMADA, scheduled.state());
        assertEquals(ElectionState.ABIERTA, opened.state());
        assertEquals(ElectionState.CERRADA, closed.state());
        assertEquals(ElectionState.PUBLICADA, published.state());
        assertThrows(IllegalStateException.class, () -> configured.open(configured.votingStart()));
        assertThrows(IllegalStateException.class,
                () -> configured.schedule(configured.candidacyDeadline().minusSeconds(1)));
        assertThrows(IllegalStateException.class, () -> opened.close(opened.votingEnd().minusSeconds(1)));
        assertThrows(IllegalStateException.class, () -> opened.publish());

        Election updated = configured.updateDates(
                Instant.parse("2026-10-02T23:59:59Z"),
                Instant.parse("2026-10-16T23:59:59Z"),
                Instant.parse("2026-11-01T23:59:59Z"),
                Instant.parse("2026-11-16T12:00:00Z"),
                Instant.parse("2026-11-16T22:00:00Z"));
        assertEquals(ElectionState.CONFIGURACION, updated.state());
        assertThrows(IllegalStateException.class, () -> scheduled.updateDates(
                configured.partyDeadline(), configured.candidacyDeadline(), configured.registrationDeadline(),
                configured.votingStart(), configured.votingEnd()));
    }

    @Test
    void partyValidatesRequiredFields() {
        Party party = TSE.GT.support.Fixtures.party(TSE.GT.support.Fixtures.PARTY_ID, Party.PartyStatus.PENDIENTE, "2000000000001");
        assertEquals("Partido Alianza Demo", party.name());

        assertThrows(IllegalArgumentException.class, () -> party(" ", "PAD", "11111111", "2000000000001"));
        assertThrows(IllegalArgumentException.class, () -> party("Partido", " ", "11111111", "2000000000001"));
        assertThrows(IllegalArgumentException.class, () -> party("Partido", "PAD", "123", "2000000000001"));
        assertThrows(IllegalArgumentException.class, () -> party("Partido", "PAD", "11111111", null));
    }

    @Test
    void partyReviewRulesBelongToTheDomain() {
        Party pending = TSE.GT.support.Fixtures.party(
                TSE.GT.support.Fixtures.PARTY_ID, Party.PartyStatus.PENDIENTE, "2000000000001");
        Party observed = pending.review(Party.PartyStatus.OBSERVADO, " corregir documento ");
        assertEquals(Party.PartyStatus.OBSERVADO, observed.status());
        assertThrows(IllegalStateException.class, () -> observed.review(Party.PartyStatus.APROBADO, null));
        Party approved = pending.review(Party.PartyStatus.APROBADO, null);
        assertEquals(Party.PartyStatus.APROBADO, approved.status());

        assertThrows(IllegalArgumentException.class, () -> pending.review(Party.PartyStatus.PENDIENTE, null));
        assertThrows(IllegalArgumentException.class, () -> pending.review(null, null));
        assertThrows(IllegalArgumentException.class, () -> pending.review(Party.PartyStatus.OBSERVADO, "  "));
        assertThrows(IllegalStateException.class, () -> approved.review(Party.PartyStatus.RECHAZADO, "Motivo"));
    }

    private Party party(String name, String acronym, String phone, String cui) {
        return new Party(UUID.randomUUID(), UUID.randomUUID(), name, acronym, phone,
                UUID.randomUUID(), UUID.randomUUID(), cui, Party.PartyStatus.PENDIENTE, 0, NOW);
    }

    @Test
    void candidacyValidatesPositionAndMunicipality() {
        Candidacy pres = TSE.GT.support.Fixtures.presidential(UUID.randomUUID(),
                TSE.GT.support.Fixtures.PARTY_ID.toString(), "Candidato", "2000000000007");
        assertEquals(Position.PRESIDENCIA, pres.position());

        assertThrows(IllegalArgumentException.class, () -> new Candidacy(UUID.randomUUID(),
                UUID.randomUUID(), UUID.randomUUID(), "2000000000007", "Candidato",
                Position.PRESIDENCIA, "0101", Candidacy.Status.APROBADO,
                UUID.randomUUID(), UUID.randomUUID(), 0, NOW));
        assertThrows(IllegalArgumentException.class, () -> new Candidacy(UUID.randomUUID(),
                UUID.randomUUID(), UUID.randomUUID(), "2000000000007", "Candidato",
                Position.ALCALDIA, null, Candidacy.Status.APROBADO,
                UUID.randomUUID(), UUID.randomUUID(), 0, NOW));
        assertThrows(IllegalArgumentException.class, () -> new Candidacy(UUID.randomUUID(),
                UUID.randomUUID(), UUID.randomUUID(), "2000000000007", "Candidato",
                Position.ALCALDIA, "0101", Candidacy.Status.APROBADO,
                null, UUID.randomUUID(), 0, NOW));
    }

    @Test
    void candidacyReviewRulesBelongToTheDomain() {
        Candidacy pending = new Candidacy(UUID.randomUUID(), TSE.GT.support.Fixtures.ELECTION_ID,
                TSE.GT.support.Fixtures.PARTY_ID, "2000000000007", "Candidato",
                Position.PRESIDENCIA, null, Candidacy.Status.PENDIENTE,
                UUID.randomUUID(), UUID.randomUUID(), 0, NOW);
        Candidacy observed = pending.review(Candidacy.Status.OBSERVADO, " revisar datos ");
        assertEquals(Candidacy.Status.OBSERVADO, observed.status());
        assertThrows(IllegalStateException.class, () -> observed.review(Candidacy.Status.APROBADO, null));
        Candidacy rejected = pending.review(Candidacy.Status.RECHAZADO, "No cumple requisitos");
        assertEquals(Candidacy.Status.RECHAZADO, rejected.status());

        assertThrows(IllegalArgumentException.class, () -> pending.review(Candidacy.Status.PENDIENTE, null));
        assertThrows(IllegalArgumentException.class, () -> pending.review(null, null));
        assertThrows(IllegalArgumentException.class, () -> pending.review(Candidacy.Status.RECHAZADO, ""));
        assertThrows(IllegalStateException.class,
                () -> rejected.review(Candidacy.Status.APROBADO, null));
    }

    @Test
    void candidacyEligibilityPolicyChecksRenapStatusAndAgeOnElectionDate() {
        CandidateEligibilityPolicy policy = new CandidateEligibilityPolicy();
        java.time.LocalDate electionDate = java.time.LocalDate.of(2026, 11, 15);
        assertDoesNotThrow(() -> policy.check(java.time.LocalDate.of(2008, 11, 15), true, electionDate));
        assertThrows(IllegalArgumentException.class,
                () -> policy.check(java.time.LocalDate.of(2000, 1, 1), false, electionDate));
        assertThrows(IllegalArgumentException.class, () -> policy.check(null, true, electionDate));
        assertThrows(IllegalArgumentException.class,
                () -> policy.check(java.time.LocalDate.of(2008, 11, 16), true, electionDate));
    }

    @Test
    void reviewRecordsValidateInput() {
        PartyReview review = new PartyReview(UUID.randomUUID(), UUID.randomUUID(),
                Party.PartyStatus.PENDIENTE, Party.PartyStatus.OBSERVADO, "Motivo", "reviewer", NOW);
        assertEquals(Party.PartyStatus.OBSERVADO, review.toStatus());
        assertThrows(IllegalArgumentException.class, () -> new PartyReview(UUID.randomUUID(), UUID.randomUUID(),
                null, Party.PartyStatus.OBSERVADO, null, "reviewer", NOW));
        assertThrows(IllegalArgumentException.class, () -> new PartyReview(UUID.randomUUID(), UUID.randomUUID(),
                null, Party.PartyStatus.OBSERVADO, null, " ", NOW));

        CandidacyReview candidacyReview = new CandidacyReview(UUID.randomUUID(), UUID.randomUUID(),
                Candidacy.Status.PENDIENTE, Candidacy.Status.RECHAZADO, "Motivo", "reviewer", NOW);
        assertEquals(Candidacy.Status.RECHAZADO, candidacyReview.toStatus());
        assertThrows(IllegalArgumentException.class, () -> new CandidacyReview(UUID.randomUUID(), UUID.randomUUID(),
                null, Candidacy.Status.OBSERVADO, null, "reviewer", NOW));
        assertThrows(IllegalArgumentException.class, () -> new CandidacyReview(UUID.randomUUID(), UUID.randomUUID(),
                null, Candidacy.Status.OBSERVADO, null, null, NOW));
    }

    @Test
    void tableOccupancyNeverLeavesItsCapacity() {
        UUID id = UUID.randomUUID();
        TableOccupancy table = new TableOccupancy(id, id, id, "C01", "T01", "01", "0101", 2, 1);

        TableOccupancy full = table.reserve();
        assertEquals(2, full.occupied());
        assertThrows(NoSeatAvailableException.class, full::reserve);
        TableOccupancy empty = full.release().release();
        assertEquals(0, empty.occupied());
        assertThrows(IllegalStateException.class, empty::release);
        assertThrows(IllegalArgumentException.class,
                () -> new TableOccupancy(id, id, id, "C01", "T01", "01", "0101", 0, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new TableOccupancy(id, id, id, "C01", "T01", "01", "0101", 10, 11));
    }

    @Test
    void seatReservationIsReleasedOnceAndCannotBeReused() {
        UUID id = UUID.randomUUID();
        UUID election = UUID.randomUUID();
        SeatReservation reservation = SeatReservation.on(
                new TableOccupancy(id, election, id, "C01", "T01", "01", "0101", 2, 1), id, NOW);

        assertDoesNotThrow(() -> reservation.requireSameRequest(election, "0101"));
        assertThrows(IllegalStateException.class, () -> reservation.requireSameRequest(election, "0102"));
        SeatReservation released = reservation.release(NOW);
        assertTrue(released.isReleased());
        assertThrows(IllegalStateException.class, () -> released.release(NOW));
        assertThrows(IllegalStateException.class, () -> released.requireSameRequest(election, "0101"));
        assertTrue(SeatReservation.releasedBeforeReserving(id, NOW).isReleased());
    }

    @Test
    void accountsValidateInvariants() {
        Account citizen = Account.citizen("2000000000001", "citizen@demo.tse.gt", "hash", NOW);
        assertEquals(Role.CITIZEN, citizen.role());
        assertEquals("2000000000001", citizen.login());
        Account staff = Account.staff("admin", "admin@demo.tse.gt", "hash", Role.ADMIN, NOW);
        assertNull(staff.cui());
        assertThrows(IllegalArgumentException.class, () -> Account.staff("citizen", "x@y.gt", "hash", Role.CITIZEN, NOW));
    }
}
