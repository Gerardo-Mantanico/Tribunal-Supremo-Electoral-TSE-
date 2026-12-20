package TSE.GT.gestion.usecases.elections.createelection.http;

import TSE.GT.gestion.domain.Election;

import java.util.UUID;

public record CreateElectionResponse(UUID id, String code, String name, String state) {
    public static CreateElectionResponse from(Election election) {
        return new CreateElectionResponse(election.id(), election.code(), election.name(), election.state().name());
    }
}
