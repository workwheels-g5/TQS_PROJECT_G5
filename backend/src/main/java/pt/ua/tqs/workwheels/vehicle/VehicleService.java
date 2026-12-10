package pt.ua.tqs.workwheels.vehicle;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.common.NotFoundException;
import pt.ua.tqs.workwheels.hub.Hub;
import pt.ua.tqs.workwheels.hub.HubRepository;

@Service
public class VehicleService {

    private final VehicleRepository vehicles;
    private final HubRepository hubs;

    public VehicleService(VehicleRepository vehicles, HubRepository hubs) {
        this.vehicles = vehicles;
        this.hubs = hubs;
    }

    /** Registers a scooter at a hub with a free slot; it becomes AVAILABLE there. */
    @Transactional
    public VehicleDto register(RegisterVehicleRequest request) {
        if (vehicles.existsByCode(request.code())) {
            throw new BusinessRuleException("scooter code already registered");
        }
        // The hub row stays locked until commit, so two registrations cannot both take the last slot.
        Hub hub = hubs.findWithLockById(request.hubId())
                .orElseThrow(() -> new NotFoundException("hub not found"));
        if (vehicles.countByHub(hub) >= hub.getCapacity()) {
            throw new BusinessRuleException("hub full");
        }
        return VehicleDto.from(vehicles.save(Vehicle.registerAt(request.code(), hub)));
    }

    /** The scooters an employee can take at the hub (R5: AVAILABLE with at least 20 % battery), sorted by code. */
    @Transactional(readOnly = true)
    public List<VehicleDto> listAvailableAt(Long hubId) {
        Hub hub = hubs.findById(hubId).orElseThrow(() -> new NotFoundException("hub not found"));
        // A hub holds at most a few dozen scooters, so filtering here keeps R5 in one place (Vehicle.isBookable).
        return vehicles.findByHubOrderByCode(hub).stream()
                .filter(Vehicle::isBookable)
                .map(VehicleDto::from)
                .toList();
    }
}
