package pt.ua.tqs.workwheels.vehicle;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import pt.ua.tqs.workwheels.hub.Hub;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    boolean existsByCode(String code);

    Optional<Vehicle> findByCode(String code);

    /** Locks the scooter row until the transaction ends, so two employees cannot start a trip on it at once. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Vehicle> findWithLockById(Long id);

    /** Scooters currently docked at the hub, whatever their state. */
    long countByHub(Hub hub);

    /** Scooters currently docked at the hub, whatever their state, sorted by code. */
    List<Vehicle> findByHubOrderByCode(Hub hub);
}
