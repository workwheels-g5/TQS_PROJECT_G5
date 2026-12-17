package pt.ua.tqs.workwheels.maintenance;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.tqs.workwheels.auth.EmployeeDirectory;
import pt.ua.tqs.workwheels.auth.EmployeeDirectory.Technician;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.common.NotFoundException;
import pt.ua.tqs.workwheels.vehicle.Vehicle;
import pt.ua.tqs.workwheels.vehicle.VehicleRepository;

/**
 * The operator's work on maintenance tickets: the open ones by SLA deadline, opening them by hand and assigning
 * them to a technician (SCRUM-36), and closing them (SCRUM-37).
 */
@Service
public class TicketService {

    private final MaintenanceTicketRepository tickets;
    private final VehicleRepository vehicles;
    private final ReservationPort reservations;
    private final EmployeeDirectory employees;
    private final Clock clock;

    public TicketService(MaintenanceTicketRepository tickets, VehicleRepository vehicles,
            ReservationPort reservations, EmployeeDirectory employees, Clock clock) {
        this.tickets = tickets;
        this.vehicles = vehicles;
        this.reservations = reservations;
        this.employees = employees;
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

    /** The open tickets assigned to this technician, in the same order. */
    @Transactional(readOnly = true)
    public List<TicketDto> openTicketsOf(String technicianEmail) {
        Instant now = clock.instant();
        return tickets.findByStatusAndAssignedToOrderByDueAtAscIdAsc(MaintenanceStatus.OPEN, technicianEmail).stream()
                .map(ticket -> TicketDto.from(ticket, now))
                .toList();
    }

    /** The technicians tickets can be assigned to. */
    @Transactional(readOnly = true)
    public List<Technician> technicians() {
        return employees.technicians();
    }

    /**
     * Opens a ticket by hand, with the deadline of its priority (R12: 24 h normal, 4 h critical). As with a fault
     * (R10), the scooter goes to maintenance, or after the trip if it is in use. Locks the scooter first, like
     * telemetry, so two operators cannot open two tickets for it at once.
     */
    @Transactional
    public TicketDto open(String vehicleCode, String reason, MaintenancePriority priority) {
        Vehicle vehicle = vehicles.findByCodeForUpdate(vehicleCode)
                .orElseThrow(() -> new NotFoundException("scooter " + vehicleCode + " not found"));
        if (tickets.existsByVehicleIdAndStatus(vehicle.getId(), MaintenanceStatus.OPEN)) {
            throw new BusinessRuleException("scooter already has an open ticket");
        }
        if (!vehicle.markForMaintenance()) {
            throw new BusinessRuleException("scooter retired");
        }
        Instant now = clock.instant();
        MaintenanceTicket ticket = tickets.save(MaintenanceTicket.open(vehicle, reason.strip(), priority, now));
        return TicketDto.from(ticket, now);
    }

    /** Gives an open ticket to a technician (an OPERATOR account); it can be handed to another one later. */
    @Transactional
    public TicketDto assign(Long id, String technicianEmail) {
        MaintenanceTicket ticket = tickets.findWithLockById(id)
                .orElseThrow(() -> new NotFoundException("ticket " + id + " not found"));
        Technician technician = employees.technician(technicianEmail)
                .orElseThrow(() -> new BusinessRuleException("not a technician"));
        Instant now = clock.instant();
        ticket.assignTo(technician.email(), now);
        return TicketDto.from(ticket, now);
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
