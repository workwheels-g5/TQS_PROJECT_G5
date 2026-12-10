package pt.ua.tqs.workwheels.hub;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface HubRepository extends JpaRepository<Hub, Long> {

    List<Hub> findAllByOrderByNameAsc();

    boolean existsByCode(String code);

    /** Locks the hub row until the transaction ends, to count and fill its slots safely. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Hub> findWithLockById(Long id);
}
