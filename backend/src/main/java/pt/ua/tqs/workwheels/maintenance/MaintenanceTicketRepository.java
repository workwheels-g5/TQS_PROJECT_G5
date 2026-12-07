package pt.ua.tqs.workwheels.maintenance;

import org.springframework.data.jpa.repository.JpaRepository;
import pt.ua.tqs.workwheels.vehicle.Vehicle;

public interface MaintenanceTicketRepository extends JpaRepository<MaintenanceTicket, Long> {

    boolean existsByVehicleAndStatus(Vehicle vehicle, TicketStatus status);
}
