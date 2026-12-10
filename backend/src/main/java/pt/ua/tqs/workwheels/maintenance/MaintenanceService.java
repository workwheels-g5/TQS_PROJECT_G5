package pt.ua.tqs.workwheels.maintenance;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pt.ua.tqs.workwheels.vehicle.Vehicle;

@Service
public class MaintenanceService {

    private final MaintenanceTicketRepository tickets;

    public MaintenanceService(MaintenanceTicketRepository tickets) {
        this.tickets = tickets;
    }

    @Transactional
    public void openCriticalTicket(
            Vehicle vehicle,
            String reason,
            Instant eventTime) {

        if (!vehicle.markForMaintenance()) {
            return;
        }

        if (tickets.existsByVehicleIdAndStatus(
                vehicle.getId(), MaintenanceStatus.OPEN)) {
            return;
        }

        MaintenanceTicket ticket = MaintenanceTicket.open(
                vehicle,
                reason,
                MaintenancePriority.CRITICAL,
                eventTime
        );

        tickets.save(ticket);
    }

    @Transactional(readOnly = true)
    public boolean hasOpenTicket(Long vehicleId) {
        return tickets.existsByVehicleIdAndStatus(
                vehicleId, MaintenanceStatus.OPEN);
    }
}
