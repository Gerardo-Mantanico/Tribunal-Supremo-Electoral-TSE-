package TSE.GT.registration.features.registervoter;

import TSE.GT.elections.api.ElectionQueryApi;
import TSE.GT.elections.domain.Election;
import TSE.GT.elections.domain.ElectionState;
import TSE.GT.registration.domain.TableSlot;
import TSE.GT.registration.domain.TableSlotRepository;
import TSE.GT.registration.domain.VoterRegistration;
import TSE.GT.registration.domain.VoterRegistrationRepository;
import TSE.GT.renap.api.CitizenRegistry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

@Service
public class RegisterVoterHandler {
    private final VoterRegistrationRepository registrations;
    private final TableSlotRepository slots;
    private final ElectionQueryApi elections;
    private final CitizenRegistry citizens;
    private final Clock clock;

    public RegisterVoterHandler(VoterRegistrationRepository registrations, TableSlotRepository slots,
                                ElectionQueryApi elections, CitizenRegistry citizens, Clock clock) {
        this.registrations = registrations; this.slots = slots; this.elections = elections;
        this.citizens = citizens; this.clock = clock;
    }

    @Transactional
    public RegisterVoterResponse execute(UUID electionId, RegisterVoterRequest request) {
        Election election = elections.requireById(electionId);
        if (election.state() != ElectionState.PROGRAMADA || !clock.instant().isBefore(election.registrationDeadline())) {
            throw new IllegalStateException("Voter registration is closed");
        }
        if (registrations.findByCitizenAndElection(request.cui(), electionId).isPresent()) {
            throw new IllegalStateException("Citizen is already registered for this election");
        }
        CitizenRegistry.Citizen citizen = citizens.findByCui(request.cui())
                .orElseThrow(() -> new IllegalArgumentException("Citizen was not found"));
        if (!citizen.enabled()) throw new IllegalArgumentException("Citizen is not enabled");

        TableSlot slot = slots.reserve(electionId, request.municipalityCode());
        if (!slot.departmentCode().equals(request.departmentCode())) {
            throw new IllegalArgumentException("Municipality does not belong to the department");
        }
        VoterRegistration registration = new VoterRegistration(UUID.randomUUID(), electionId, request.cui(),
                slot.tableId(), slot.centerId(), slot.departmentCode(), slot.municipalityCode(), citizen.enabled(), clock.instant());
        return RegisterVoterResponse.from(registrations.save(registration));
    }
}
