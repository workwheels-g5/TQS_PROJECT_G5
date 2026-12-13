package pt.ua.tqs.workwheels.trip;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** R3: how many scooters a department may have in use (reserved or riding) at the same time. */
@Entity
@Table(name = "department_quota")
public class DepartmentQuota {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String department;

    @Column(name = "max_scooters", nullable = false)
    private int maxScooters;

    protected DepartmentQuota() {
        // required by JPA
    }

    DepartmentQuota(String department, int maxScooters) {
        this.department = department;
        this.maxScooters = maxScooters;
    }

    boolean allowsOneMoreThan(long inUse) {
        return inUse < maxScooters;
    }
}
