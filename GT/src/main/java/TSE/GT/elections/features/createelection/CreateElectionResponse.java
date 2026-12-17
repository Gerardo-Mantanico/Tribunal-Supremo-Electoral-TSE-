package TSE.GT.elections.features.createelection;

import TSE.GT.elections.domain.Election;

import java.util.UUID;

public record CreateElectionResponse(UUID id, String code, String name, String state) {
    static CreateElectionResponse from(Election election) {
        return new CreateElectionResponse(election.id(), election.code(), election.name(), election.state().name());
    }
}
