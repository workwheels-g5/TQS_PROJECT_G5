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
import java.time.Instant;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.hub.Hub;
import pt.ua.tqs.workwheels.vehicle.Vehicle;

/** An employee's ride on a scooter, from the hub where it starts to the hub where it ends. */
@Entity
@Table(name = "trip")
public class Trip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    /** Until login exists (SCRUM-24) the employee is identified by the company email. */
    @Column(name = "employee_email", nullable = false)
    private String employeeEmail;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "start_hub_id")
    private Hub startHub;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "end_hub_id")
    private Hub endHub;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private TripStatus status;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    protected Trip() {
        // required by JPA
    }

    private Trip(Vehicle vehicle, String employeeEmail, Hub startHub, Instant startedAt) {
        this.vehicle = vehicle;
        this.employeeEmail = employeeEmail;
        this.startHub = startHub;
        this.startedAt = startedAt;
        this.status = TripStatus.ACTIVE;
    }

    static Trip start(Vehicle vehicle, String employeeEmail, Hub startHub, Instant at) {
        return new Trip(vehicle, employeeEmail, startHub, at);
    }

    void end(Hub destination, Instant at) {
        if (status != TripStatus.ACTIVE) {
            throw new BusinessRuleException("trip already ended");
        }
        this.endHub = destination;
        this.endedAt = at;
        this.status = TripStatus.COMPLETED;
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

    public Hub getStartHub() {
        return startHub;
    }

    public Hub getEndHub() {
        return endHub;
    }

    public TripStatus getStatus() {
        return status;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getEndedAt() {
        return endedAt;
    }
}
