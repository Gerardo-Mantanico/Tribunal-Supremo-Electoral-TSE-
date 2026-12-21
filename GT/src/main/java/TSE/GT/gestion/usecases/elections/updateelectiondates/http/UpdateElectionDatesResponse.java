package TSE.GT.gestion.usecases.elections.updateelectiondates.http;

import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.gestion.domain.Election;

import java.time.Instant;
import java.util.UUID;

public record UpdateElectionDatesResponse(
        UUID id, String code, String name, Instant partyDeadline, Instant candidacyDeadline,
        Instant registrationDeadline, Instant votingStart, Instant votingEnd, ElectionState state,
        long version
) {
    public static UpdateElectionDatesResponse from(Election election) {
        return new UpdateElectionDatesResponse(
                election.id(), election.code(), election.name(), election.partyDeadline(),
                election.candidacyDeadline(), election.registrationDeadline(), election.votingStart(),
                election.votingEnd(), election.state(), election.version());
    }
}
