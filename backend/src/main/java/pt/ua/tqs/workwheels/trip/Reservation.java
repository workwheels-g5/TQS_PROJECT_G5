package pt.ua.tqs.workwheels.trip;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.vehicle.Vehicle;

/** A scooter held for an employee for 10 minutes (R6). It only changes while the scooter row is locked. */
@Entity
@Table(name = "reservation")
public class Reservation {

    /** R6: how long the scooter is held. */
    static final Duration HOLD_DURATION = Duration.ofMinutes(10);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    /** The company email of the employee, in lower case (same as Trip). */
    @Column(name = "employee_email", nullable = false)
    private String employeeEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ReservationStatus status;

    @Column(name = "reserved_at", nullable = false)
    private Instant reservedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    protected Reservation() {
        // required by JPA
    }

    private Reservation(Vehicle vehicle, String employeeEmail, Instant reservedAt) {
        this.vehicle = vehicle;
        this.employeeEmail = employeeEmail;
        this.reservedAt = reservedAt;
        this.expiresAt = reservedAt.plus(HOLD_DURATION);
        this.status = ReservationStatus.ACTIVE;
    }

    static Reservation hold(Vehicle vehicle, String employeeEmail, Instant at) {
        return new Reservation(vehicle, employeeEmail, at);
    }

    /** R6: still valid at exactly 10 minutes, overdue after that. */
    boolean isOverdueAt(Instant now) {
        return status == ReservationStatus.ACTIVE && now.isAfter(expiresAt);
    }

    /** The trip starts in time. */
    void fulfil(Instant now) {
        if (status != ReservationStatus.ACTIVE || isOverdueAt(now)) {
            throw new BusinessRuleException("reservation expired");
        }
        this.status = ReservationStatus.FULFILLED;
    }

    void expire() {
        if (status != ReservationStatus.ACTIVE) {
            throw new IllegalStateException("reservation " + id + " is not active");
        }
        this.status = ReservationStatus.EXPIRED;
    }

    void cancel() {
        if (status != ReservationStatus.ACTIVE) {
            throw new BusinessRuleException("reservation not active");
        }
        this.status = ReservationStatus.CANCELLED;
    }

    public Long getId() {
        return id;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public String getEmployeeEmail() {
        return employeeEmail;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public Instant getReservedAt() {
        return reservedAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }
}
