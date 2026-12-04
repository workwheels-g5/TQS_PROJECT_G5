package pt.ua.tqs.workwheels.vehicle;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import pt.ua.tqs.workwheels.hub.Hub;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    boolean existsByCode(String code);

    Optional<Vehicle> findByCode(String code);

    /** Scooters currently docked at the hub, whatever their state. */
    long countByHub(Hub hub);
}
