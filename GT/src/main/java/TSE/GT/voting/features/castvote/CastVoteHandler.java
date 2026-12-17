package TSE.GT.voting.features.castvote;

import TSE.GT.candidacies.api.BallotApi;
import TSE.GT.elections.api.ElectionQueryApi;
import TSE.GT.elections.domain.Election;
import TSE.GT.elections.domain.ElectionState;
import TSE.GT.registration.api.RegistrationQueryApi;
import TSE.GT.voting.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.LocalDate;
import java.util.*;

@Service
public class CastVoteHandler {
    private final ParticipationRepository participations;
    private final BallotRepository ballots;
    private final ElectionQueryApi elections;
    private final RegistrationQueryApi registrations;
    private final BallotApi ballotApi;
    private final Clock clock;

    public CastVoteHandler(ParticipationRepository participations, BallotRepository ballots, ElectionQueryApi elections,
                           RegistrationQueryApi registrations, BallotApi ballotApi, Clock clock) {
        this.participations=participations; this.ballots=ballots; this.elections=elections;
        this.registrations=registrations; this.ballotApi=ballotApi; this.clock=clock;
    }

    @Transactional
    public CastVoteResponse execute(UUID electionId, CastVoteRequest request) {
        Election election = elections.requireById(electionId);
        if (election.state() != ElectionState.ABIERTA || clock.instant().isBefore(election.votingStart())
                || !clock.instant().isBefore(election.votingEnd())) {
            throw new IllegalStateException("Election is not accepting votes");
        }
        RegistrationQueryApi.Assignment assignment = registrations.findAssignment(request.cui(), electionId);
        List<BallotApi.BallotEntry> validEntries = ballotApi.ballotFor(electionId, assignment.municipalityCode());
        Map<UUID, BallotApi.BallotEntry> entries = validEntries.stream().collect(
                java.util.stream.Collectors.toMap(BallotApi.BallotEntry::candidacyId, value -> value));
        EnumSet<TSE.GT.candidacies.domain.Position> expected = EnumSet.noneOf(TSE.GT.candidacies.domain.Position.class);
        validEntries.forEach(value -> expected.add(value.position()));
        if (request.selections().size() != expected.size()) throw new IllegalArgumentException("One selection is required per position");

        EnumSet<TSE.GT.candidacies.domain.Position> seen = EnumSet.noneOf(TSE.GT.candidacies.domain.Position.class);
        List<Selection> selections = request.selections().stream().map(value -> {
            if (!seen.add(value.position())) throw new IllegalArgumentException("Duplicate position");
            if (value.blank() != (value.candidacyId() == null)) throw new IllegalArgumentException("Invalid blank selection");
            if (!value.blank()) {
                BallotApi.BallotEntry entry = entries.get(value.candidacyId());
                if (entry == null || entry.position() != value.position()
                        || (entry.municipalityCode() != null && !entry.municipalityCode().equals(assignment.municipalityCode()))) {
                    throw new IllegalArgumentException("Candidacy is not on the voter's ballot");
                }
            }
            return new Selection(value.position(), value.candidacyId(), value.blank());
        }).toList();
        if (!seen.equals(expected)) throw new IllegalArgumentException("A position is missing");

        UUID ballotId = UUID.randomUUID();
        participations.save(new Participation(electionId, request.cui(), assignment.tableId(), LocalDate.now(clock)));
        ballots.save(new Ballot(ballotId, electionId, assignment.municipalityCode(), selections));
        return new CastVoteResponse(ballotId);
    }
}
