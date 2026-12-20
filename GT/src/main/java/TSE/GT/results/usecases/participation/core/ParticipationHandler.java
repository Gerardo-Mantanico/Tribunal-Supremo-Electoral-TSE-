package TSE.GT.results.usecases.participation.core;

import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionSnapshot;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.electorado.core.moduleapi.RegistrationQueryApi;
import TSE.GT.gestion.core.moduleapi.VenueSnapshotApi;
import TSE.GT.voting.core.moduleapi.VotingQueryApi;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class ParticipationHandler {
    private static final EnumSet<ElectionState> VISIBLE_FROM =
            EnumSet.of(ElectionState.ABIERTA, ElectionState.CERRADA, ElectionState.PUBLICADA);
    private final ElectionQueryApi elections;
    private final RegistrationQueryApi registrations;
    private final VotingQueryApi voting;
    private final VenueSnapshotApi venues;

    public ParticipationHandler(ElectionQueryApi elections, RegistrationQueryApi registrations,
                                VotingQueryApi voting, VenueSnapshotApi venues) {
        this.elections = elections;
        this.registrations = registrations;
        this.voting = voting;
        this.venues = venues;
    }

    public ParticipationResponse execute(UUID electionId, String level, String code) {
        ElectionSnapshot election = elections.requireById(electionId);
        if (!VISIBLE_FROM.contains(election.state())) {
            throw new IllegalStateException("Participation is only available from the ABIERTA state");
        }
        String normalizedLevel = level == null ? "NACIONAL" : level.trim().toUpperCase();
        String normalizedCode = code == null || code.isBlank() ? null : code.trim();

        long registered;
        long accepted;
        switch (normalizedLevel) {
            case "NACIONAL" -> {
                if (normalizedCode != null) {
                    throw new IllegalArgumentException("NACIONAL level must not include a code");
                }
                registered = registrations.countRegistered(electionId);
                accepted = voting.acceptedBallotsByMunicipality(electionId).values().stream()
                        .mapToLong(Long::longValue).sum();
            }
            case "DEPARTAMENTAL" -> {
                if (normalizedCode == null) {
                    throw new IllegalArgumentException("DEPARTAMENTAL level requires a code");
                }
                registered = registrations.registeredByDepartment(electionId)
                        .getOrDefault(normalizedCode, 0L);
                Map<String, String> departmentByMunicipality = new HashMap<>();
                venues.snapshot(electionId).forEach(v ->
                        departmentByMunicipality.putIfAbsent(v.municipalityCode(), v.departmentCode()));
                accepted = voting.acceptedBallotsByMunicipality(electionId).entrySet().stream()
                        .filter(entry -> normalizedCode.equals(departmentByMunicipality.get(entry.getKey())))
                        .mapToLong(Map.Entry::getValue).sum();
            }
            case "MUNICIPAL" -> {
                if (normalizedCode == null) {
                    throw new IllegalArgumentException("MUNICIPAL level requires a code");
                }
                registered = registrations.registeredByMunicipality(electionId)
                        .getOrDefault(normalizedCode, 0L);
                accepted = voting.acceptedBallotsByMunicipality(electionId)
                        .getOrDefault(normalizedCode, 0L);
            }
            default -> throw new IllegalArgumentException("Unsupported participation level: " + level);
        }

        BigDecimal participation = percentage(accepted, registered);
        BigDecimal abstention = registered == 0
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.valueOf(100).subtract(participation).max(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                        .setScale(2, RoundingMode.HALF_UP);
        return new ParticipationResponse(electionId, normalizedLevel, normalizedCode,
                registered, accepted, participation, abstention);
    }

    private static BigDecimal percentage(long part, long total) {
        if (total == 0) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal value = BigDecimal.valueOf(part).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
        return value.min(BigDecimal.valueOf(100).setScale(2, RoundingMode.HALF_UP));
    }
}
