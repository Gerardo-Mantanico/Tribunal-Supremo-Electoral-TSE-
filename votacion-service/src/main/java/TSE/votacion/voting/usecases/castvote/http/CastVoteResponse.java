package TSE.votacion.voting.usecases.castvote.http;

import java.util.UUID;

/** Acuse neutro: confirma que el voto se recibió sin identificar la papeleta. */
public record CastVoteResponse(UUID electionId, String status) {
    static CastVoteResponse received(UUID electionId) {
        return new CastVoteResponse(electionId, "VOTO_RECIBIDO");
    }
}
