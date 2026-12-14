package pt.ua.tqs.workwheels.trip;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.tqs.workwheels.auth.EmployeeDirectory;
import pt.ua.tqs.workwheels.auth.Role;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.common.ForbiddenException;
import pt.ua.tqs.workwheels.common.NotFoundException;
import pt.ua.tqs.workwheels.vehicle.Vehicle;
import pt.ua.tqs.workwheels.vehicle.VehicleRepository;

/**
 * Reservations (R3, R6, R8). Rows are always locked in the order employee, scooter, department quota, here and in
 * TripService, so concurrent requests wait for each other instead of deadlocking.
 */
@Service
public class ReservationService {

    private final ReservationRepository reservations;
    private final TripRepository trips;
    private final VehicleRepository vehicles;
    private final DepartmentQuotaRepository quotas;
    private final EmployeeDirectory employees;
    private final Clock clock;

    public ReservationService(ReservationRepository reservations, TripRepository trips, VehicleRepository vehicles,
            DepartmentQuotaRepository quotas, EmployeeDirectory employees, Clock clock) {
        this.reservations = reservations;
        this.trips = trips;
        this.vehicles = vehicles;
        this.quotas = quotas;
        this.employees = employees;
        this.clock = clock;
    }

    /**
     * Holds a scooter for 10 minutes (R6): inside the operating hours (R2), no other active reservation or trip
     * (R8), an AVAILABLE scooter with at least 20 % battery (R5) and a department below its quota (R3).
     */
    @Transactional
    public ReservationDto reserve(String employeeEmail, Long vehicleId) {
        Instant now = clock.instant();
        if (!OperatingHours.isOpenAt(now)) {
            throw new BusinessRuleException(OperatingHours.CLOSED_REASON);
        }
        String employee = employeeEmail.trim().toLowerCase(Locale.ROOT);
        Optional<String> department = employees.lockAndGetDepartment(employee);
        Vehicle vehicle = vehicles.findWithLockById(vehicleId)
                .orElseThrow(() -> new NotFoundException("scooter not found"));
        if (trips.existsByEmployeeEmailAndStatus(employee, TripStatus.ACTIVE)) {
            throw new BusinessRuleException("employee already has an active trip");
        }
        if (reservations.findByEmployeeEmailAndStatus(employee, ReservationStatus.ACTIVE).isPresent()) {
            throw new BusinessRuleException("employee already has an active reservation");
        }
        vehicle.reserve();
        requireQuota(department);
        return ReservationDto.from(reservations.save(Reservation.hold(vehicle, employee, now)));
    }

    /** A reservation can be read by its owner and by operators and admins, like a trip. */
    @Transactional(readOnly = true)
    public ReservationDto get(Long id, String employeeEmail, Role role) {
        Reservation reservation = reservations.findById(id)
                .orElseThrow(() -> new NotFoundException("reservation " + id + " not found"));
        if (role != Role.OPERATOR && role != Role.ADMIN
                && !reservation.getEmployeeEmail().equals(employeeEmail.trim().toLowerCase(Locale.ROOT))) {
            throw new ForbiddenException("not your reservation");
        }
        return ReservationDto.from(reservation);
    }

    /**
     * Called when a trip starts, with the employee and the scooter already locked. If the employee reserved this
     * scooter the reservation is used up and the scooter is free for them to ride; it already counts for the
     * quota. Without a reservation the department needs a free place in its quota (R3).
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void claimForTrip(Vehicle vehicle, String employee, Optional<String> department, Instant now) {
        Optional<Reservation> held = reservations.findByEmployeeEmailAndStatus(employee, ReservationStatus.ACTIVE);
        if (held.isEmpty()) {
            requireQuota(department);
            return;
        }
        Reservation reservation = held.get();
        if (!reservation.getVehicle().getId().equals(vehicle.getId())) {
            throw new BusinessRuleException("employee already has an active reservation");
        }
        reservation.fulfil(now);
        vehicle.releaseReservation();
    }

    /** Scooters whose reservation is over time, for the expiry job. */
    @Transactional(readOnly = true)
    public List<Long> scootersWithOverdueReservation() {
        return reservations.findVehicleIdsWithOverdueReservation(clock.instant());
    }

    /**
     * R6: expires the overdue reservation of the scooter, which returns to AVAILABLE. It is checked again with the
     * scooter locked, because the trip may have started in the meantime.
     */
    @Transactional
    public void expireReservationOf(Long vehicleId) {
        Vehicle vehicle = vehicles.findWithLockById(vehicleId)
                .orElseThrow(() -> new NotFoundException("scooter not found"));
        reservations.findByVehicleIdAndStatus(vehicleId, ReservationStatus.ACTIVE)
                .filter(reservation -> reservation.isOverdueAt(clock.instant()))
                .ifPresent(reservation -> {
                    reservation.expire();
                    vehicle.releaseReservation();
                });
    }

    /** R3: reserved and riding scooters both count. A department without a quota has no limit. */
    private void requireQuota(Optional<String> department) {
        department.ifPresent(name -> quotas.findWithLockByDepartmentIgnoreCase(name).ifPresent(quota -> {
            long inUse = trips.countActiveByDepartment(name) + reservations.countActiveByDepartment(name);
            if (!quota.allowsOneMoreThan(inUse)) {
                throw new BusinessRuleException("department quota");
            }
        }));
    }
}
