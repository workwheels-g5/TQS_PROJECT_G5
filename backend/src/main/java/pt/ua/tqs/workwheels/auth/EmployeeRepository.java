package pt.ua.tqs.workwheels.auth;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

interface EmployeeRepository extends JpaRepository<Employee, Long> {

    boolean existsByEmail(String email);

    Optional<Employee> findByEmail(String email);

    /** Locks the account row until the transaction ends (see EmployeeDirectory). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Employee> findWithLockByEmail(String email);

    /** The accounts with this role, by name (see EmployeeDirectory#technicians). */
    List<Employee> findByRoleOrderByNameAscEmailAsc(Role role);
}
