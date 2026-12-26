package TSE.votacion.voting.usecases.castvote.core;

import TSE.votacion.replica.core.moduleapi.BallotApi;
import TSE.votacion.replica.core.moduleapi.ElectionQueryApi;
import TSE.votacion.replica.core.moduleapi.ElectionSnapshot;
import TSE.votacion.replica.core.moduleapi.RegistrationQueryApi;
import TSE.votacion.voting.domain.Ballot;
import TSE.votacion.voting.domain.BallotPaper;
import TSE.votacion.voting.domain.BallotRepository;
import TSE.votacion.voting.domain.Participation;
import TSE.votacion.voting.domain.ParticipationRepository;
import TSE.votacion.voting.domain.Selection;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Emite un voto. La mesa se averigua antes de abrir la transacción porque puede requerir una llamada remota; la
 * participación y la papeleta se guardan juntas, con la elección protegida frente al cierre.
 * Nada aquí devuelve ni registra qué papeleta depositó el ciudadano.
 */
@Service
public class CastVoteHandler {
    private final ParticipationRepository participations;
    private final BallotRepository ballots;
    private final ElectionQueryApi elections;
    private final RegistrationQueryApi registrations;
    private final BallotApi ballotApi;
    private final Clock clock;
    private final TransactionOperations transaction;

    public CastVoteHandler(ParticipationRepository participations, BallotRepository ballots,
                           ElectionQueryApi elections, RegistrationQueryApi registrations, BallotApi ballotApi,
                           Clock clock, TransactionOperations transaction) {
        this.participations = participations;
        this.ballots = ballots;
        this.elections = elections;
        this.registrations = registrations;
        this.ballotApi = ballotApi;
        this.clock = clock;
        this.transaction = transaction;
    }

    public void execute(UUID electionId, String citizenCui, CastVoteCommand command) {
        requireAcceptingVotes(elections.requireById(electionId));
        if (participations.existsByElectionAndCitizen(electionId, citizenCui)) {
            throw alreadyVoted();
        }
        RegistrationQueryApi.Assignment assignment = registrations.findAssignment(citizenCui, electionId);
        Ballot ballot = paperFor(electionId, assignment.municipalityCode()).cast(selections(command));

        transaction.executeWithoutResult(status -> {
            requireAcceptingVotes(elections.requireHoldingClose(electionId));
            if (!participations.registerOnce(new Participation(electionId, citizenCui, assignment.tableId(),
                    LocalDate.now(clock)))) {
                throw alreadyVoted();
            }
            ballots.save(ballot);
        });
    }

    private BallotPaper paperFor(UUID electionId, String municipalityCode) {
        return new BallotPaper(electionId, municipalityCode, ballotApi.ballotFor(electionId, municipalityCode).stream()
                .map(entry -> new BallotPaper.Option(entry.position(), entry.candidacyId())).toList());
    }

    private static List<Selection> selections(CastVoteCommand command) {
        return command.selections().stream()
                .map(value -> new Selection(value.position(), value.candidacyId(), value.blank())).toList();
    }

    private void requireAcceptingVotes(ElectionSnapshot election) {
        if (!election.acceptsVotes(clock.instant())) {
            throw new IllegalStateException("Election is not accepting votes");
        }
    }

    private static IllegalStateException alreadyVoted() {
        return new IllegalStateException("Citizen has already voted in this election");
    }
}
