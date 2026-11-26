package pt.ua.tqs.workwheels.vehicle;

import org.springframework.data.jpa.repository.JpaRepository;
import pt.ua.tqs.workwheels.hub.Hub;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    boolean existsByCode(String code);

    /** Scooters currently docked at the hub, whatever their state. */
    long countByHub(Hub hub);
}
