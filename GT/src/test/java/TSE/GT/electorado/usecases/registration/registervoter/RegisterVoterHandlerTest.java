package TSE.GT.electorado.usecases.registration.registervoter;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import TSE.GT.electorado.core.moduleapi.ElectionRegistrationPort;
import TSE.GT.electorado.core.moduleapi.IdentityQueryApi;
import TSE.GT.platform.notifications.api.NotificationApi;
import TSE.GT.electorado.domain.TableSlot;
import TSE.GT.electorado.domain.CitizenEligibilityPolicy;
import TSE.GT.electorado.core.port.out.TableSlotRepository;
import TSE.GT.electorado.domain.VoterRegistration;
import TSE.GT.electorado.core.port.out.VoterRegistrationRepository;
import TSE.GT.electorado.usecases.registration.registervoter.core.RegisterVoterHandler;
import TSE.GT.electorado.usecases.registration.registervoter.core.RegisterVoterCommand;
import TSE.GT.electorado.usecases.registration.registervoter.core.RegisterVoterResult;
import TSE.GT.electorado.core.moduleapi.CitizenRegistry;
import TSE.GT.support.Fixtures;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class RegisterVoterHandlerTest {
    private static final UUID TABLE_ID = UUID.fromString("50000000-0000-0000-0000-000000000001");
    private static final UUID CENTER_ID = UUID.fromString("60000000-0000-0000-0000-000000000001");
    private static final String CUI = "2000000000021";

    private final VoterRegistrationRepository registrations = mock(VoterRegistrationRepository.class);
    private final TableSlotRepository slots = mock(TableSlotRepository.class);
    private final ElectionRegistrationPort elections = mock(ElectionRegistrationPort.class);
    private final CitizenRegistry citizens = mock(CitizenRegistry.class);
    private final IdentityQueryApi identities = mock(IdentityQueryApi.class);
    private final NotificationApi notifications = mock(NotificationApi.class);
    private final RegisterVoterHandler handler = new RegisterVoterHandler(registrations, slots, elections,
            citizens, identities, notifications, Fixtures.clock("2026-10-20T12:00:00Z"),
            new CitizenEligibilityPolicy());

    @Test
    void registersVoterInFreeSlotAndNotifiesCitizen() {
        when(elections.requireRegistrationContext(Fixtures.ELECTION_ID)).thenReturn(registrationContext(true));
        when(registrations.findByCitizenAndElection(CUI, Fixtures.ELECTION_ID)).thenReturn(Optional.empty());
        when(citizens.findByCui(CUI)).thenReturn(Optional.of(
                new CitizenRegistry.Citizen(CUI, LocalDate.of(2000, 1, 1), true, "01", "0101")));
        TableSlot slot = new TableSlot(TABLE_ID, Fixtures.ELECTION_ID, CENTER_ID, "C01", "T01", "01", "0101", 300, 4);
        when(slots.reserve(Fixtures.ELECTION_ID, "0101")).thenReturn(slot);
        when(registrations.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(identities.findByCui(CUI)).thenReturn(Optional.of(
                new IdentityQueryApi.CitizenAccount(CUI, CUI, "citizen21@demo.tse.gt")));

        RegisterVoterResult response = handler.execute(command());

        assertEquals(TABLE_ID, response.tableId());
        assertEquals(CENTER_ID, response.centerId());
        ArgumentCaptor<VoterRegistration> saved = ArgumentCaptor.forClass(VoterRegistration.class);
        verify(registrations).save(saved.capture());
        assertTrue(saved.getValue().enabledAtRegistration());
        ArgumentCaptor<NotificationApi.NotificationCommand> notification =
                ArgumentCaptor.forClass(NotificationApi.NotificationCommand.class);
        verify(notifications).notify(notification.capture());
        assertEquals("EMPADRONAMIENTO", notification.getValue().process());
        assertEquals("citizen21@demo.tse.gt", notification.getValue().recipient());
        assertTrue(notification.getValue().body().contains("T01"));
    }

    @Test
    void skipsNotificationWhenCitizenHasNoAccount() {
        when(elections.requireRegistrationContext(Fixtures.ELECTION_ID)).thenReturn(registrationContext(true));
        when(registrations.findByCitizenAndElection(CUI, Fixtures.ELECTION_ID)).thenReturn(Optional.empty());
        when(citizens.findByCui(CUI)).thenReturn(Optional.of(
                new CitizenRegistry.Citizen(CUI, LocalDate.of(2000, 1, 1), true, "01", "0101")));
        when(slots.reserve(Fixtures.ELECTION_ID, "0101")).thenReturn(
                new TableSlot(TABLE_ID, Fixtures.ELECTION_ID, CENTER_ID, "C01", "T01", "01", "0101", 300, 4));
        when(registrations.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(identities.findByCui(CUI)).thenReturn(Optional.empty());

        handler.execute(command());

        verify(notifications, never()).notify(any());
    }

    @Test
    void rejectsClosedOrDuplicateRegistration() {
        when(elections.requireRegistrationContext(Fixtures.ELECTION_ID)).thenReturn(registrationContext(false));
        assertThrows(IllegalStateException.class, () -> handler.execute(command()));

        when(elections.requireRegistrationContext(Fixtures.ELECTION_ID)).thenReturn(registrationContext(true));
        when(registrations.findByCitizenAndElection(CUI, Fixtures.ELECTION_ID))
                .thenReturn(Optional.of(new VoterRegistration(UUID.randomUUID(), Fixtures.ELECTION_ID, CUI,
                        TABLE_ID, CENTER_ID, "01", "0101", true, Fixtures.clock("2026-10-20T12:00:00Z").instant())));
        assertThrows(IllegalStateException.class, () -> handler.execute(command()));
        verify(slots, never()).reserve(any(), anyString());
    }

    @Test
    void rejectsUnknownDisabledOrUnderageCitizens() {
        when(elections.requireRegistrationContext(Fixtures.ELECTION_ID)).thenReturn(registrationContext(true));
        when(registrations.findByCitizenAndElection(CUI, Fixtures.ELECTION_ID)).thenReturn(Optional.empty());

        when(citizens.findByCui(CUI)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> handler.execute(command()));

        when(citizens.findByCui(CUI)).thenReturn(Optional.of(new CitizenRegistry.Citizen(CUI, LocalDate.of(2000, 1, 1), false)));
        assertThrows(IllegalArgumentException.class, () -> handler.execute(command()));

        when(citizens.findByCui(CUI)).thenReturn(Optional.of(new CitizenRegistry.Citizen(CUI, null, true)));
        assertThrows(IllegalArgumentException.class, () -> handler.execute(command()));

        when(citizens.findByCui(CUI)).thenReturn(Optional.of(new CitizenRegistry.Citizen(CUI, LocalDate.of(2010, 1, 1), true)));
        assertThrows(IllegalArgumentException.class, () -> handler.execute(command()));
        verify(slots, never()).reserve(any(), anyString());
    }

    @Test
    void assignsTheMunicipalityValidatedByRenap() {
        when(elections.requireRegistrationContext(Fixtures.ELECTION_ID)).thenReturn(registrationContext(true));
        when(registrations.findByCitizenAndElection(CUI, Fixtures.ELECTION_ID)).thenReturn(Optional.empty());
        when(citizens.findByCui(CUI)).thenReturn(Optional.of(
                new CitizenRegistry.Citizen(CUI, LocalDate.of(2000, 1, 1), true, "01", "0102")));
        when(slots.reserve(Fixtures.ELECTION_ID, "0102")).thenReturn(
                new TableSlot(TABLE_ID, Fixtures.ELECTION_ID, CENTER_ID, "C03", "T05", "01", "0102", 300, 3));
        when(registrations.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        handler.execute(command());

        verify(slots).reserve(Fixtures.ELECTION_ID, "0102");
        verify(slots, never()).reserve(Fixtures.ELECTION_ID, "0101");
    }

    @Test
    void rejectsCitizenWithoutResidenceFromRenap() {
        when(elections.requireRegistrationContext(Fixtures.ELECTION_ID)).thenReturn(registrationContext(true));
        when(registrations.findByCitizenAndElection(CUI, Fixtures.ELECTION_ID)).thenReturn(Optional.empty());
        when(citizens.findByCui(CUI)).thenReturn(Optional.of(
                new CitizenRegistry.Citizen(CUI, LocalDate.of(2000, 1, 1), true)));

        assertThrows(IllegalStateException.class, () -> handler.execute(command()));
        verify(slots, never()).reserve(any(), anyString());
        verify(registrations, never()).save(any());
    }

    private static ElectionRegistrationPort.RegistrationContext registrationContext(boolean open) {
        return new ElectionRegistrationPort.RegistrationContext(
                open,
                java.time.Instant.parse("2026-10-31T23:59:59Z"),
                java.time.Instant.parse("2026-11-15T12:00:00Z"));
    }

    private static RegisterVoterCommand command() {
        return new RegisterVoterCommand(Fixtures.ELECTION_ID, CUI);
    }
}
