package TSE.GT.voting.usecases.castvote.core;

import TSE.GT.gestion.core.moduleapi.BallotApi;
import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionSnapshot;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.electorado.core.moduleapi.RegistrationQueryApi;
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
    public CastVoteResult execute(UUID electionId, String citizenCui, CastVoteCommand command) {
        ElectionSnapshot election = elections.requireById(electionId);
        var now = clock.instant();
        if (election.state() != ElectionState.ABIERTA || now.isBefore(election.votingStart())
                || !now.isBefore(election.votingEnd())) {
            throw new IllegalStateException("Election is not accepting votes");
        }
        if (participations.existsByElectionAndCitizen(electionId, citizenCui)) {
            throw new IllegalStateException("Citizen has already voted in this election");
        }
        RegistrationQueryApi.Assignment assignment = registrations.findAssignment(citizenCui, electionId);
        List<BallotApi.BallotEntry> validEntries = ballotApi.ballotFor(electionId, assignment.municipalityCode());
        Map<UUID, BallotApi.BallotEntry> entries = validEntries.stream().collect(
                java.util.stream.Collectors.toMap(BallotApi.BallotEntry::candidacyId, value -> value));
        EnumSet<Position> expected = EnumSet.noneOf(Position.class);
        validEntries.forEach(value -> expected.add(value.position()));
        if (command.selections().size() != expected.size()) throw new IllegalArgumentException("One selection is required per position");

        EnumSet<Position> seen = EnumSet.noneOf(Position.class);
        List<Selection> selections = command.selections().stream().map(value -> {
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
        participations.save(new Participation(electionId, citizenCui, assignment.tableId(), LocalDate.now(clock)));
        ballots.save(new Ballot(ballotId, electionId, assignment.municipalityCode(), selections));
        return new CastVoteResult(ballotId);
    }
}
