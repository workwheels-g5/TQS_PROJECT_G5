package pt.ua.tqs.workwheels.trip;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface DepartmentQuotaRepository extends JpaRepository<DepartmentQuota, Long> {

    /** Locks the quota until the transaction ends, so two colleagues cannot both take the last scooter. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<DepartmentQuota> findWithLockByDepartmentIgnoreCase(String department);
}
