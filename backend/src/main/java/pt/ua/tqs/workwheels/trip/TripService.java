package pt.ua.tqs.workwheels.trip;

import java.time.Clock;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pt.ua.tqs.workwheels.auth.EmployeeDirectory;
import pt.ua.tqs.workwheels.auth.Role;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.common.ForbiddenException;
import pt.ua.tqs.workwheels.common.NotFoundException;
import pt.ua.tqs.workwheels.hub.Hub;
import pt.ua.tqs.workwheels.hub.HubRepository;
import pt.ua.tqs.workwheels.hub.HubService;
import pt.ua.tqs.workwheels.maintenance.MaintenanceService;
import pt.ua.tqs.workwheels.vehicle.Vehicle;
import pt.ua.tqs.workwheels.vehicle.VehicleRepository;

@Service
public class TripService {

    /** How many hubs with free space are suggested when the destination is full. */
    static final int NEAREST_HUBS = 3;

    private final TripRepository trips;
    private final VehicleRepository vehicles;
    private final HubRepository hubs;
    private final HubService hubService;
    private final Clock clock;
    private final MaintenanceService maintenanceService;
    private final ReservationService reservations;
    private final EmployeeDirectory employees;

    public TripService(TripRepository trips, VehicleRepository vehicles, HubRepository hubs, HubService hubService,
            Clock clock, MaintenanceService maintenanceService, ReservationService reservations,
            EmployeeDirectory employees) {
        this.trips = trips;
        this.vehicles = vehicles;
        this.hubs = hubs;
        this.hubService = hubService;
        this.clock = clock;
        this.maintenanceService = maintenanceService;
        this.reservations = reservations;
        this.employees = employees;
    }

    /**
     * Starts a trip of the employee of the token, on the scooter they reserved or without reservation: checklist
     * confirmed (R11), inside the operating hours (R2), no other active trip or reservation for the employee (R8),
     * a scooter that is free for them with at least 20 % battery (R5), and a department below its quota (R3).
     */
    @Transactional
    public TripDto start(String employeeEmail, StartTripRequest request) {
        if (!request.checklistConfirmed()) {
            throw new BusinessRuleException("safety checklist not confirmed");
        }
        var now = clock.instant();
        if (!OperatingHours.isOpenAt(now)) {
            throw new BusinessRuleException(OperatingHours.CLOSED_REASON);
        }

        String employee = normalise(employeeEmail);
        Optional<String> department = employees.lockAndGetDepartment(employee);
        // The scooter row stays locked until commit, so two employees cannot both take it.
        Vehicle vehicle = vehicles.findWithLockById(request.vehicleId())
                .orElseThrow(() -> new NotFoundException("scooter not found"));
        if (trips.existsByEmployeeEmailAndStatus(employee, TripStatus.ACTIVE)) {
            throw new BusinessRuleException("employee already has an active trip");
        }
        reservations.claimForTrip(vehicle, employee, department, now);
        Hub startHub = vehicle.getHub();
        vehicle.startRide();
        return TripDto.from(trips.save(Trip.start(vehicle, employee, startHub, now)));
    }

    /**
     * Ends the trip, only for its owner, at a hub with a free slot (R7). At a full hub it is rejected and the
     * nearest hubs with free space are returned in the problem detail ("nearestHubs").
     */
    @Transactional
    public TripDto end(Long tripId, String employeeEmail, EndTripRequest request) {
        Trip trip = trips.findWithLockById(tripId).orElseThrow(() -> tripNotFound(tripId));
        requireOwner(trip, normalise(employeeEmail));
        if (trip.getStatus() != TripStatus.ACTIVE) {
            throw new BusinessRuleException("trip already ended");
        }

        // Same hub lock as registering a scooter, so the last free slot cannot be taken twice.
        Hub destination = hubs.findWithLockById(request.hubId())
                .orElseThrow(() -> new NotFoundException("hub not found"));
        if (vehicles.countByHub(destination) >= destination.getCapacity()) {
            throw new BusinessRuleException("hub full",
                    Map.of("nearestHubs", hubService.nearestWithFreeSpace(destination, NEAREST_HUBS)));
        }

        // Lock the scooter to prevent concurrent fault events from interfering with trip completion.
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

    /** A trip can be read by its owner and by operators and admins. */
    @Transactional(readOnly = true)
    public TripDto get(Long tripId, String employeeEmail, Role role) {
        Trip trip = trips.findById(tripId).orElseThrow(() -> tripNotFound(tripId));
        if (role != Role.OPERATOR && role != Role.ADMIN) {
            requireOwner(trip, normalise(employeeEmail));
        }
        return TripDto.from(trip);
    }

    /** The ACTIVE trip of the employee, so the UI finds it again after a reload. */
    @Transactional(readOnly = true)
    public Optional<TripDto> active(String employeeEmail) {
        return trips.findByEmployeeEmailAndStatus(normalise(employeeEmail), TripStatus.ACTIVE).map(TripDto::from);
    }

    private static String normalise(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static void requireOwner(Trip trip, String employee) {
        if (!trip.getEmployeeEmail().equals(employee)) {
            throw new ForbiddenException("not your trip");
        }
    }

    private static NotFoundException tripNotFound(Long tripId) {
        return new NotFoundException("trip " + tripId + " not found");
    }
}
