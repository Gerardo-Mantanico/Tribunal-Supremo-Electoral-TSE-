package TSE.empadronamiento.usecases.registervoter.http;

import TSE.empadronamiento.domain.RegistrationSaga;
import TSE.empadronamiento.domain.Seat;

import java.util.UUID;

public record RegisterVoterResponse(UUID id, UUID sagaId, UUID electionId, UUID tableId, String tableCode,
                                    UUID centerId, String centerCode, String departmentCode,
                                    String municipalityCode) {
    static RegisterVoterResponse from(RegistrationSaga saga) {
        Seat seat = saga.requireSeat();
        return new RegisterVoterResponse(saga.id(), saga.id(), saga.electionId(), seat.tableId(), seat.tableCode(),
                seat.centerId(), seat.centerCode(), seat.departmentCode(), seat.municipality().value());
    }
}
