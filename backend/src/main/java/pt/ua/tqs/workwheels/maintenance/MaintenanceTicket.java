package pt.ua.tqs.workwheels.maintenance;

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
import pt.ua.tqs.workwheels.vehicle.Vehicle;

/** A repair a technician must do on a scooter before its SLA deadline (R12). */
@Entity
@Table(name = "maintenance_ticket")
public class MaintenanceTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id")
    private Vehicle vehicle;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private TicketPriority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private TicketStatus status;

    @Column(nullable = false, length = 64)
    private String reason;

    @Column(name = "opened_at", nullable = false)
    private Instant openedAt;

    @Column(name = "due_at", nullable = false)
    private Instant dueAt;

    protected MaintenanceTicket() {
        // required by JPA
    }

    private MaintenanceTicket(Vehicle vehicle, TicketPriority priority, String reason, Instant openedAt) {
        this.vehicle = vehicle;
        this.priority = priority;
        this.status = TicketStatus.OPEN;
        this.reason = reason;
        this.openedAt = openedAt;
        this.dueAt = openedAt.plus(priority.sla());
    }

    /** Opens a ticket due within the SLA of its priority (R12: 24 h, critical 4 h). */
    public static MaintenanceTicket open(Vehicle vehicle, TicketPriority priority, String reason, Instant at) {
        return new MaintenanceTicket(vehicle, priority, reason, at);
    }

    public Long getId() {
        return id;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public TicketPriority getPriority() {
        return priority;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public String getReason() {
        return reason;
    }

    public Instant getOpenedAt() {
        return openedAt;
    }

    public Instant getDueAt() {
        return dueAt;
    }
}
