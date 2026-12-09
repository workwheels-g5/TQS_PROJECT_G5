package pt.ua.tqs.workwheels.trip;

import java.time.Clock;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.common.NotFoundException;
import pt.ua.tqs.workwheels.hub.Hub;
import pt.ua.tqs.workwheels.hub.HubRepository;
import pt.ua.tqs.workwheels.hub.HubService;
import pt.ua.tqs.workwheels.maintenance.MaintenanceService;
import pt.ua.tqs.workwheels.vehicle.Vehicle;
import pt.ua.tqs.workwheels.vehicle.VehicleRepository;

@Service
public class TripService {

    static final int NEAREST_HUBS = 3;

    private final TripRepository trips;
    private final VehicleRepository vehicles;
    private final HubRepository hubs;
    private final HubService hubService;
    private final Clock clock;
    private final MaintenanceService maintenanceService;

    public TripService(TripRepository trips, VehicleRepository vehicles, HubRepository hubs, HubService hubService,
            Clock clock, MaintenanceService maintenanceService) {
        this.trips = trips;
        this.vehicles = vehicles;
        this.hubs = hubs;
        this.hubService = hubService;
        this.clock = clock;
        this.maintenanceService = maintenanceService;
    }

    @Transactional
    public TripDto start(StartTripRequest request) {
        if (!request.checklistConfirmed()) {
            throw new BusinessRuleException("safety checklist not confirmed");
        }
        var now = clock.instant();
        if (!OperatingHours.isOpenAt(now)) {
            throw new BusinessRuleException("outside operating hours (07:00-20:00)");
        }

        Vehicle vehicle = vehicles.findWithLockById(request.vehicleId())
                .orElseThrow(() -> new NotFoundException("scooter not found"));
        String employee = request.employeeEmail().trim().toLowerCase(Locale.ROOT);
        if (trips.existsByEmployeeEmailAndStatus(employee, TripStatus.ACTIVE)) {
            throw new BusinessRuleException("employee already has an active trip");
        }
        Hub startHub = vehicle.getHub();
        vehicle.startRide();
        return TripDto.from(trips.save(Trip.start(vehicle, employee, startHub, now)));
    }

    @Transactional
    public TripDto end(Long tripId, EndTripRequest request) {
        Trip trip = trips.findWithLockById(tripId).orElseThrow(() -> tripNotFound(tripId));
        if (trip.getStatus() != TripStatus.ACTIVE) {
            throw new BusinessRuleException("trip already ended");
        }

        Hub destination = hubs.findWithLockById(request.hubId())
                .orElseThrow(() -> new NotFoundException("hub not found"));
        if (vehicles.countByHub(destination) >= destination.getCapacity()) {
            throw new BusinessRuleException("hub full",
                    Map.of("nearestHubs", hubService.nearestWithFreeSpace(destination, NEAREST_HUBS)));
        }

        Vehicle vehicle = vehicles.findWithLockById(trip.getVehicle().getId())
        .orElseThrow(() -> new NotFoundException("scooter not found"));
        trip.end(destination, clock.instant());
        vehicle.endRideAt(destination);


        // Defer maintenance until the active trip has ended.
        if (maintenanceService.hasOpenTicket(vehicle.getId())) {
            vehicle.markForMaintenance();
        }

        return TripDto.from(trip);
    }

    @Transactional(readOnly = true)
    public TripDto get(Long tripId) {
        return TripDto.from(trips.findById(tripId).orElseThrow(() -> tripNotFound(tripId)));
    }

    private static NotFoundException tripNotFound(Long tripId) {
        return new NotFoundException("trip " + tripId + " not found");
    }
}