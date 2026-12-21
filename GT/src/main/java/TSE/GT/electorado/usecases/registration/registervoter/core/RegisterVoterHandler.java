package TSE.GT.electorado.usecases.registration.registervoter.core;

import TSE.GT.electorado.core.moduleapi.ElectionRegistrationPort;
import TSE.GT.electorado.core.moduleapi.IdentityQueryApi;
import TSE.GT.platform.notifications.api.NotificationApi;
import TSE.GT.electorado.domain.TableSlot;
import TSE.GT.electorado.core.port.out.TableSlotRepository;
import TSE.GT.electorado.domain.VoterRegistration;
import TSE.GT.electorado.core.port.out.VoterRegistrationRepository;
import TSE.GT.electorado.core.moduleapi.CitizenRegistry;
import TSE.GT.electorado.domain.EligibilityPolicy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.ZoneId;
import java.util.UUID;

@Service
public class RegisterVoterHandler {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Guatemala");
    private final VoterRegistrationRepository registrations;
    private final TableSlotRepository slots;
    private final ElectionRegistrationPort elections;
    private final CitizenRegistry citizens;
    private final IdentityQueryApi identities;
    private final NotificationApi notifications;
    private final Clock clock;
    private final EligibilityPolicy eligibility;

    public RegisterVoterHandler(VoterRegistrationRepository registrations, TableSlotRepository slots,
                                ElectionRegistrationPort elections, CitizenRegistry citizens,
                                IdentityQueryApi identities, NotificationApi notifications, Clock clock,
                                EligibilityPolicy eligibility) {
        this.registrations = registrations; this.slots = slots; this.elections = elections;
        this.citizens = citizens; this.identities = identities; this.notifications = notifications;
        this.clock = clock; this.eligibility = eligibility;
    }

    @Transactional
    public RegisterVoterResult execute(RegisterVoterCommand command) {
        UUID electionId = command.electionId();
        String citizenCui = command.citizenCui();
        ElectionRegistrationPort.RegistrationContext election = elections.requireRegistrationContext(electionId);
        if (!election.registrationOpen() || !clock.instant().isBefore(election.registrationDeadline())) {
            throw new IllegalStateException("Voter registration is closed");
        }
        if (registrations.findByCitizenAndElection(citizenCui, electionId).isPresent()) {
            throw new IllegalStateException("Citizen is already registered for this election");
        }
        CitizenRegistry.Citizen citizen = citizens.findByCui(citizenCui)
                .orElseThrow(() -> new IllegalArgumentException("Citizen was not found"));
        eligibility.check(citizen.birthDate(), citizen.enabled(),
                election.votingStart().atZone(BUSINESS_ZONE).toLocalDate());

        // §6: la asignación usa el municipio de residencia validado por RENAP, no un dato del cliente.
        if (citizen.municipalityCode() == null || citizen.municipalityCode().isBlank()) {
            throw new IllegalStateException("RENAP did not return the citizen's municipality of residence");
        }
        TableSlot slot = slots.reserve(electionId, citizen.municipalityCode());
        VoterRegistration registration = new VoterRegistration(UUID.randomUUID(), electionId, citizenCui,
                slot.tableId(), slot.centerId(), slot.departmentCode(), slot.municipalityCode(), citizen.enabled(), clock.instant());
        VoterRegistration saved = registrations.save(registration);

        identities.findByCui(citizenCui).ifPresent(account ->
                notifications.notify(new NotificationApi.NotificationCommand(account.email(), "EMPADRONAMIENTO",
                        "Empadronamiento confirmado",
                        "Su empadronamiento fue confirmado. Centro: " + slot.centerCode()
                                + ", Mesa: " + slot.tableCode() + ".",
                        null)));
        return RegisterVoterResult.from(saved);
    }
}
