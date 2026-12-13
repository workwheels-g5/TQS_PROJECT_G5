package pt.ua.tqs.workwheels.trip;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    Optional<Reservation> findByEmployeeEmailAndStatus(String employeeEmail, ReservationStatus status);

    Optional<Reservation> findByVehicleIdAndStatus(Long vehicleId, ReservationStatus status);

    /** Scooters held by a reservation that should already have expired (R6). */
    @Query("SELECT r.vehicle.id FROM Reservation r WHERE r.status = ACTIVE AND r.expiresAt < :now ORDER BY r.id")
    List<Long> findVehicleIdsWithOverdueReservation(@Param("now") Instant now);

    /** Active reservations of the employees of a department (R3). */
    @Query("""
            SELECT COUNT(r) FROM Reservation r WHERE r.status = ACTIVE AND r.employeeEmail IN
                (SELECT e.email FROM Employee e WHERE LOWER(e.department) = LOWER(:department))""")
    long countActiveByDepartment(@Param("department") String department);
}
