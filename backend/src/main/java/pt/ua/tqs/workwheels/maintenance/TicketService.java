package pt.ua.tqs.workwheels.maintenance;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.tqs.workwheels.common.NotFoundException;
import pt.ua.tqs.workwheels.vehicle.Vehicle;
import pt.ua.tqs.workwheels.vehicle.VehicleRepository;

/** The operator's work on maintenance tickets: the open ones by SLA deadline (SCRUM-36) and closing them (SCRUM-37). */
@Service
public class TicketService {

    private final MaintenanceTicketRepository tickets;
    private final VehicleRepository vehicles;
    private final ReservationPort reservations;
    private final Clock clock;

    public TicketService(MaintenanceTicketRepository tickets, VehicleRepository vehicles,
            ReservationPort reservations, Clock clock) {
        this.tickets = tickets;
        this.vehicles = vehicles;
        this.reservations = reservations;
        this.clock = clock;
    }

    /** Open tickets, least time left to the SLA deadline first; the overdue ones are flagged (R12). */
    @Transactional(readOnly = true)
    public List<TicketDto> openTickets() {
        Instant now = clock.instant();
        return tickets.findByStatusOrderByDueAtAscIdAsc(MaintenanceStatus.OPEN).stream()
                .map(ticket -> TicketDto.from(ticket, now))
                .toList();
    }

    /**
     * Records the intervention, closes the ticket and returns its scooter to the fleet, AVAILABLE; a reservation
     * made before the fault and still active ends. Refused while the scooter is still on a trip: the ticket stays
     * open, so the scooter goes to maintenance when the trip ends.
     * Locks the ticket, then the scooter: telemetry, trips and reservations lock the scooter but never a ticket,
     * so they cannot wait for each other; with the scooter locked, its reservations cannot change.
     */
    @Transactional
    public TicketDto close(Long id, String intervention) {
        MaintenanceTicket ticket = tickets.findWithLockById(id)
                .orElseThrow(() -> new NotFoundException("ticket " + id + " not found"));
        Vehicle vehicle = vehicles.findWithLockById(ticket.getVehicle().getId())
                .orElseThrow(() -> new IllegalStateException("scooter of ticket " + id + " not found"));
        Instant now = clock.instant();
        ticket.close(intervention.strip(), now);
        vehicle.returnToFleet();
        reservations.endActiveReservationOf(vehicle.getId());
        return TicketDto.from(ticket, now);
    }
}
