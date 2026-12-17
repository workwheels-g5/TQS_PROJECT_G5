package pt.ua.tqs.workwheels.trip;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TripRepository extends JpaRepository<Trip, Long> {

    boolean existsByEmployeeEmailAndStatus(String employeeEmail, TripStatus status);

    Optional<Trip> findByEmployeeEmailAndStatus(String employeeEmail, TripStatus status);

    /** Locks the trip row until the transaction ends, so the same trip cannot be ended twice at once. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Trip> findWithLockById(Long id);

    /** Active trips of the employees of a department (R3). */
    @Query("""
            SELECT COUNT(t) FROM Trip t WHERE t.status = ACTIVE AND t.employeeEmail IN
                (SELECT e.email FROM Employee e WHERE LOWER(e.department) = LOWER(:department))""")
    long countActiveByDepartment(@Param("department") String department);
}
