package pt.ua.tqs.workwheels.vehicle;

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
import pt.ua.tqs.workwheels.hub.Hub;

/** An e-scooter of the fleet. */
@Entity
@Table(name = "vehicle")
public class Vehicle {

    /** New scooters are delivered fully charged; telemetry updates the level afterwards. */
    static final int FULL_BATTERY = 100;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hub_id")
    private Hub hub;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private VehicleStatus status;

    @Column(name = "battery_level", nullable = false)
    private int batteryLevel;

    protected Vehicle() {
        // required by JPA
    }

    private Vehicle(String code, Hub hub) {
        this.code = code;
        this.hub = hub;
        this.status = VehicleStatus.AVAILABLE;
        this.batteryLevel = FULL_BATTERY;
    }

    /** A newly registered scooter is AVAILABLE at the hub where it was registered. */
    public static Vehicle registerAt(String code, Hub hub) {
        return new Vehicle(code, hub);
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public Hub getHub() {
        return hub;
    }

    public VehicleStatus getStatus() {
        return status;
    }

    public int getBatteryLevel() {
        return batteryLevel;
    }
}
