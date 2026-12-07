package pt.ua.tqs.workwheels.vehicle;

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
}
