package TSE.empadronamiento.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegistrationSagaTest {
    private static final Instant NOW = Instant.parse("2026-12-26T12:00:00Z");
    private static final SagaFailure FAILURE = new SagaFailure(SagaFailure.Code.REGISTRO_FALLIDO, "motivo");
    private static final Seat SEAT = new Seat(UUID.randomUUID(), "T01", UUID.randomUUID(), "C01", "01",
            new MunicipalityCode("0101"));

    @Test
    void successfulRunRecordsItsFiveSteps() {
        RegistrationSaga saga = withSeat();
        saga.completed(NOW);

        assertThat(saga.state()).isEqualTo(SagaState.COMPLETADA);
        assertThat(saga.snapshot().steps()).extracting(SagaStep::name).containsExactly(
                SagaStep.Name.VALIDAR_SOLICITUD, SagaStep.Name.VALIDAR_CIUDADANO, SagaStep.Name.RESERVAR_LUGAR,
                SagaStep.Name.REGISTRAR_PADRON, SagaStep.Name.CONFIRMAR);
        assertThat(VoterRegistration.from(saga, NOW).id()).isEqualTo(saga.id());
    }

    @Test
    void failureAfterReservingEndsCompensated() {
        RegistrationSaga saga = withSeat();
        saga.compensationRequired(FAILURE, NOW);
        saga.releasePending("monolito caído", NOW);
        saga.releasePending("monolito caído", NOW);
        assertThat(saga.state().isFinal()).isFalse();
        assertThat(saga.hasOutcome()).isTrue();
        saga.compensated(NOW);

        assertThat(saga.state()).isEqualTo(SagaState.COMPENSADA);
        assertThat(saga.failure()).contains(FAILURE);
        assertThat(saga.snapshot().steps()).hasSize(5);
        assertThat(saga.snapshot().steps().getLast().outcome()).isEqualTo(SagaStep.Outcome.COMPLETADO);
    }

    @Test
    void aSeatThatMayBeReservedCannotBeForgotten() {
        assertThatThrownBy(() -> withSeat().rejected(FAILURE, NOW)).isInstanceOf(IllegalStateException.class);
        RegistrationSaga compensating = withSeat();
        compensating.compensationRequired(FAILURE, NOW);
        assertThatThrownBy(() -> compensating.completed(NOW)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void stepsCannotBeSkippedNorRepeated() {
        RegistrationSaga saga = start();
        assertThatThrownBy(() -> saga.seatReserved(SEAT, NOW)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> saga.compensationRequired(FAILURE, NOW)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(saga::requireSeat).isInstanceOf(IllegalStateException.class);
        saga.rejected(FAILURE, NOW);
        assertThatThrownBy(() -> saga.citizenValidated(new MunicipalityCode("0101"), "a@b.gt", NOW))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void valueObjectsRejectInvalidData() {
        for (String cui : new String[]{null, "", "123", "20000000000A1"}) {
            assertThatThrownBy(() -> new Cui(cui)).isInstanceOf(IllegalArgumentException.class);
        }
        assertThatThrownBy(() -> new MunicipalityCode(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SagaFailure(null, "x")).isInstanceOf(IllegalArgumentException.class);
        assertThat(new SagaFailure(SagaFailure.Code.CONFLICTO, "x".repeat(900)).reason()).hasSize(500);
    }

    @Test
    void electionClosesItsRegistrationAtTheDeadline() {
        RegistrationElection election = new RegistrationElection(UUID.randomUUID(), "E", "E", NOW,
                NOW.plusSeconds(60), NOW.plusSeconds(120));
        election.requireOpenAt(NOW.minusMillis(1));
        assertThatThrownBy(() -> election.requireOpenAt(NOW)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new RegistrationElection(UUID.randomUUID(), "E", "E", NOW, NOW.minusSeconds(1), NOW))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static RegistrationSaga start() {
        return RegistrationSaga.start(UUID.randomUUID(), new Cui("2000000000001"), NOW);
    }

    private static RegistrationSaga withSeat() {
        RegistrationSaga saga = start();
        saga.citizenValidated(new MunicipalityCode("0101"), "a@b.gt", NOW);
        saga.seatReserved(SEAT, NOW);
        return saga;
    }
}
