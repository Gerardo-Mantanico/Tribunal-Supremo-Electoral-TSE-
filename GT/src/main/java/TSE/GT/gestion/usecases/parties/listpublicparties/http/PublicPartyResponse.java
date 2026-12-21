package TSE.GT.gestion.usecases.parties.listpublicparties.http;

import TSE.GT.gestion.domain.Party;

import java.util.UUID;

/** Datos públicos de un partido aprobado: sin CUI del representante ni documentos privados (§1). */
public record PublicPartyResponse(
        UUID id, UUID electionId, String name, String acronym, String phone, UUID logoFileId
) {
    public static PublicPartyResponse from(Party party) {
        return new PublicPartyResponse(
                party.id(), party.electionId(), party.name(), party.acronym(), party.phone(),
                party.logoFileId());
    }
}
