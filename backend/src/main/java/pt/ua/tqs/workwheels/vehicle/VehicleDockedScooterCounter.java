package pt.ua.tqs.workwheels.vehicle;

import org.springframework.stereotype.Component;
import pt.ua.tqs.workwheels.hub.DockedScooterCounter;
import pt.ua.tqs.workwheels.hub.Hub;

/** Counts the scooters whose current hub is the given one. */
@Component
class VehicleDockedScooterCounter implements DockedScooterCounter {

    private final VehicleRepository vehicles;

    VehicleDockedScooterCounter(VehicleRepository vehicles) {
        this.vehicles = vehicles;
    }

    @Override
    public long countDockedAt(Hub hub) {
        return vehicles.countByHub(hub);
    }
}
