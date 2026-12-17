package pt.ua.tqs.workwheels.maintenance;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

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
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.vehicle.Vehicle;

@Entity
@Table(name = "maintenance_ticket")
public class MaintenanceTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @Column(nullable = false, length = 100)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private MaintenancePriority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private MaintenanceStatus status;

    @Column(name = "opened_at", nullable = false)
    private Instant openedAt;

    @Column(name = "due_at", nullable = false)
    private Instant dueAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Column(length = 255)
    private String intervention;

    @Column(name = "assigned_to")
    private String assignedTo;

    @Column(name = "assigned_at")
    private Instant assignedAt;

    protected MaintenanceTicket() {
        // Required by JPA
    }

    private MaintenanceTicket(
            Vehicle vehicle,
            String reason,
            MaintenancePriority priority,
            Instant openedAt) {

        this.vehicle = Objects.requireNonNull(vehicle);
        this.reason = Objects.requireNonNull(reason);
        this.priority = Objects.requireNonNull(priority);
        this.openedAt = Objects.requireNonNull(openedAt);
        this.status = MaintenanceStatus.OPEN;

        long slaHours = priority == MaintenancePriority.CRITICAL
                ? 4 : 24;

        this.dueAt = openedAt.plus(slaHours, ChronoUnit.HOURS);
    }

    public static MaintenanceTicket open(
            Vehicle vehicle,
            String reason,
            MaintenancePriority priority,
            Instant openedAt) {

        return new MaintenanceTicket(
                vehicle, reason, priority, openedAt);
    }

    /**
     * SCRUM-37: the technician closes the ticket with the intervention made.
     * The repair time for the KPIs is closedAt - openedAt.
     */
    public void close(String intervention, Instant closedAt) {
        if (status != MaintenanceStatus.OPEN) {
            throw new BusinessRuleException("ticket already closed");
        }
        this.intervention = Objects.requireNonNull(intervention);
        this.closedAt = Objects.requireNonNull(closedAt);
        this.status = MaintenanceStatus.CLOSED;
    }

    /** SCRUM-36: an open ticket is overdue once its SLA deadline has passed (R12). */
    public boolean isOverdueAt(Instant now) {
        return status == MaintenanceStatus.OPEN && now.isAfter(dueAt);
    }

    /** SCRUM-36: the ticket is given to a technician; while it is open it can be handed to another one. */
    public void assignTo(String technicianEmail, Instant at) {
        if (status != MaintenanceStatus.OPEN) {
            throw new BusinessRuleException("ticket already closed");
        }
        this.assignedTo = Objects.requireNonNull(technicianEmail);
        this.assignedAt = Objects.requireNonNull(at);
    }

    public Long getId() {
        return id;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public String getReason() {
        return reason;
    }

    public MaintenancePriority getPriority() {
        return priority;
    }

    public MaintenanceStatus getStatus() {
        return status;
    }

    public Instant getOpenedAt() {
        return openedAt;
    }

    public Instant getDueAt() {
        return dueAt;
    }

    public Instant getClosedAt() {
        return closedAt;
    }

    public String getIntervention() {
        return intervention;
    }

    public String getAssignedTo() {
        return assignedTo;
    }

    public Instant getAssignedAt() {
        return assignedAt;
    }
}
