package pt.ua.tqs.workwheels.maintenance;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface MaintenanceTicketRepository
        extends JpaRepository<MaintenanceTicket, Long> {

    boolean existsByVehicleIdAndStatus(
            Long vehicleId,
            MaintenanceStatus status
    );

    /** SCRUM-36: least time left to the deadline first, with the scooter and its hub in the same query. */
    @EntityGraph(attributePaths = {"vehicle", "vehicle.hub"})
    List<MaintenanceTicket> findByStatusOrderByDueAtAscIdAsc(MaintenanceStatus status);

    /** SCRUM-36: the same list, only the tickets assigned to this technician. */
    @EntityGraph(attributePaths = {"vehicle", "vehicle.hub"})
    List<MaintenanceTicket> findByStatusAndAssignedToOrderByDueAtAscIdAsc(MaintenanceStatus status, String assignedTo);

    /** Locks the ticket row until the transaction ends, so two technicians cannot close it at once. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<MaintenanceTicket> findWithLockById(Long id);
}
