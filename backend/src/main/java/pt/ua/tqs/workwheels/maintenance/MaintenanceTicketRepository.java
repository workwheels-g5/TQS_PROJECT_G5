package pt.ua.tqs.workwheels.maintenance;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MaintenanceTicketRepository
        extends JpaRepository<MaintenanceTicket, Long> {

    boolean existsByVehicleIdAndStatus(
            Long vehicleId,
            MaintenanceStatus status
    );
}
