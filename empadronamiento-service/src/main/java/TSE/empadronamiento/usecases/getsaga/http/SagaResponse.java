package TSE.empadronamiento.usecases.getsaga.http;

import TSE.empadronamiento.domain.RegistrationSaga;
import TSE.empadronamiento.domain.SagaFailure;
import TSE.empadronamiento.domain.SagaState;
import TSE.empadronamiento.domain.SagaStep;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SagaResponse(UUID id, UUID electionId, String citizenCui, SagaState state, String failureCode,
                           String failureReason, List<Step> steps, Instant startedAt, Instant updatedAt) {
    public record Step(String name, String outcome, String detail, Instant at) {
        static Step from(SagaStep step) {
            return new Step(step.name().name(), step.outcome().name(), step.detail(), step.at());
        }
    }

    public static SagaResponse from(RegistrationSaga saga) {
        RegistrationSaga.Snapshot data = saga.snapshot();
        SagaFailure failure = data.failure();
        return new SagaResponse(data.id(), data.electionId(), data.citizen().value(), data.state(),
                failure == null ? null : failure.code().name(), failure == null ? null : failure.reason(),
                data.steps().stream().map(Step::from).toList(), data.startedAt(), data.updatedAt());
    }
}
