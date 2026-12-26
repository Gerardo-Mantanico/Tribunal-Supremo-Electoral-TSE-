package TSE.GT.gestion.usecases.venues.seatreservations.core;

import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.gestion.domain.NoSeatAvailableException;
import TSE.GT.gestion.domain.SeatReservation;
import TSE.GT.gestion.domain.SeatReservationRepository;
import TSE.GT.gestion.domain.TableOccupancy;
import TSE.GT.gestion.domain.TableOccupancyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;

/** Paso 3 de la SAGA de empadronamiento (reservar) y su compensación (liberar). Ambas son idempotentes. */
@Service
public class SeatReservationHandler {
    private final TableOccupancyRepository tables;
    private final SeatReservationRepository reservations;
    private final ElectionQueryApi elections;
    private final Clock clock;

    public SeatReservationHandler(TableOccupancyRepository tables, SeatReservationRepository reservations,
                                  ElectionQueryApi elections, Clock clock) {
        this.tables = tables;
        this.reservations = reservations;
        this.elections = elections;
        this.clock = clock;
    }

    @Transactional
    public ReservedSeat reserve(ReserveSeatCommand command) {
        Optional<SeatReservation> existing = reservations.lockAndFind(command.reservationId());
        if (existing.isPresent()) {
            existing.get().requireSameRequest(command.electionId(), command.municipalityCode());
            return ReservedSeat.of(command.reservationId(), tables.lockById(existing.get().tableId()));
        }
        // La fecha límite la valida empadronamiento, que es dueño del padrón; aquí manda el estado de la elección.
        if (elections.requireById(command.electionId()).state() != ElectionState.PROGRAMADA) {
            throw new IllegalStateException("Seats can only be reserved while the election is PROGRAMADA");
        }
        TableOccupancy reserved = tables.lockFirstAvailable(command.electionId(), command.municipalityCode())
                .orElseThrow(NoSeatAvailableException::new)
                .reserve();
        tables.save(reserved);
        reservations.save(SeatReservation.on(reserved, command.reservationId(), clock.instant()));
        return ReservedSeat.of(command.reservationId(), reserved);
    }

    @Transactional
    public void release(UUID reservationId) {
        Optional<SeatReservation> existing = reservations.lockAndFind(reservationId);
        if (existing.isEmpty()) {
            reservations.save(SeatReservation.releasedBeforeReserving(reservationId, clock.instant()));
            return;
        }
        SeatReservation reservation = existing.get();
        if (reservation.isReleased()) {
            return;
        }
        tables.save(tables.lockById(reservation.tableId()).release());
        reservations.save(reservation.release(clock.instant()));
    }
}
