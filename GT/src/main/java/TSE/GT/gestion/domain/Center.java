package TSE.GT.gestion.domain;

import java.util.UUID;

public record Center(
        UUID id,
        UUID electionId,
        String code,
        String name,
        String address,
        String departmentCode,
        String municipalityCode
) {
}
