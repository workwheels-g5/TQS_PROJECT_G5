package pt.ua.tqs.workwheels.maintenance;

import java.time.Duration;
import java.time.Instant;
import pt.ua.tqs.workwheels.hub.Hub;
import pt.ua.tqs.workwheels.vehicle.Vehicle;

/**
 * A maintenance ticket as the operator sees it. {@code overdue}: still open after its SLA deadline (R12).
 * {@code hubCode} is empty while the scooter is on a trip; the closing fields are empty while the ticket is open;
 * {@code assignedTo} is the technician's email, empty until the ticket is assigned.
 */
public record TicketDto(
        Long id,
        Long vehicleId,
        String vehicleCode,
        String hubCode,
        String reason,
        MaintenancePriority priority,
        MaintenanceStatus status,
        Instant openedAt,
        Instant dueAt,
        boolean overdue,
        Instant closedAt,
        String intervention,
        Long repairMinutes,
        String assignedTo,
        Instant assignedAt) {

    static TicketDto from(MaintenanceTicket ticket, Instant now) {
        Vehicle vehicle = ticket.getVehicle();
        Hub hub = vehicle.getHub();
        Long repairMinutes = ticket.getClosedAt() == null ? null
                : Duration.between(ticket.getOpenedAt(), ticket.getClosedAt()).toMinutes();
        return new TicketDto(ticket.getId(), vehicle.getId(), vehicle.getCode(), hub == null ? null : hub.getCode(),
                ticket.getReason(), ticket.getPriority(), ticket.getStatus(), ticket.getOpenedAt(),
                ticket.getDueAt(), ticket.isOverdueAt(now), ticket.getClosedAt(), ticket.getIntervention(),
                repairMinutes, ticket.getAssignedTo(), ticket.getAssignedAt());
    }
}
