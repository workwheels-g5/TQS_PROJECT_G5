package pt.ua.tqs.workwheels.maintenance;

import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.tqs.workwheels.vehicle.Vehicle;

@Service
public class MaintenanceService {

    private static final Logger log = LoggerFactory.getLogger(MaintenanceService.class);

    private final MaintenanceTicketRepository tickets;

    public MaintenanceService(MaintenanceTicketRepository tickets) {
        this.tickets = tickets;
    }

    /**
     * R10: a scooter with a critical battery or a reported fault goes to maintenance and gets a critical ticket
     * (due in 4 h, R12). While a ticket is open, no second one is opened for the same scooter.
     */
    @Transactional
    public void openAutomaticTicket(Vehicle vehicle, String reason, Instant at) {
        vehicle.sendToMaintenance();
        if (tickets.existsByVehicleAndStatus(vehicle, TicketStatus.OPEN)) {
            log.debug("{} already has an open ticket; {} not opened", vehicle.getCode(), reason);
            return;
        }
        tickets.save(MaintenanceTicket.open(vehicle, TicketPriority.CRITICAL, reason, at));
        log.info("Ticket opened for {} ({})", vehicle.getCode(), reason);
    }
}
