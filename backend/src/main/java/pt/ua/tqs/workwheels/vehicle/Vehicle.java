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
import java.time.Instant;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.hub.Hub;

/** An e-scooter of the fleet. */
@Entity
@Table(name = "vehicle")
public class Vehicle {

    /** New scooters are delivered fully charged; telemetry updates the level afterwards. */
    static final int FULL_BATTERY = 100;

    /** R5: minimum battery to reserve or start a trip. */
    public static final int MIN_BATTERY_TO_BOOK = 20;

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

    @Column(nullable = false)
    private boolean locked = true;

    private Double latitude;

    private Double longitude;

    @Column(name = "speed_kmh", nullable = false)
    private double speedKmh;

    @Column(name = "last_telemetry_at")
    private Instant lastTelemetryAt;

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

    public boolean isLocked() {
        return locked;
    }

    public Double getLatitude() {
        return latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public double getSpeedKmh() {
        return speedKmh;
    }

    public Instant getLastTelemetryAt() {
        return lastTelemetryAt;
    }

    /** R5: only an AVAILABLE scooter with at least 20 % battery can be reserved or ridden. */
    public boolean isBookable() {
        return status == VehicleStatus.AVAILABLE && batteryLevel >= MIN_BATTERY_TO_BOOK;
    }

    /**
     * Stores a telemetry reading. Readings older than (or as old as) the last one stored are ignored,
     * because MQTT does not guarantee the order in which they arrive.
     *
     * @return whether the reading was applied
     */
    public boolean recordTelemetry(Instant at, int battery, boolean isLocked, Double lat, Double lon, double speed) {
        if (lastTelemetryAt != null && !at.isAfter(lastTelemetryAt)) {
            return false;
        }
        this.lastTelemetryAt = at;
        this.batteryLevel = battery;
        this.locked = isLocked;
        this.latitude = lat;
        this.longitude = lon;
        this.speedKmh = speed;
        return true;
    }

    public boolean markForMaintenance() {
        if (status == VehicleStatus.RETIRED) {
            return false;
        }

        if (status != VehicleStatus.IN_USE) {
            this.status = VehicleStatus.MAINTENANCE;
        }

        return true;
    }

    /**
     * Its maintenance ticket was closed (SCRUM-37): a scooter in MAINTENANCE is AVAILABLE again at its hub.
     * A scooter still in use cannot come back yet: its maintenance waits for the end of the trip.
     */
    public void returnToFleet() {
        if (status == VehicleStatus.IN_USE) {
            throw new BusinessRuleException("scooter still in use");
        }
        if (status == VehicleStatus.MAINTENANCE) {
            this.status = VehicleStatus.AVAILABLE;
        }
    }


    /** Starts a ride (R5): the scooter must be AVAILABLE with at least 20 % battery; it leaves its hub. */
    public void startRide() {
        requireBookable();
        this.status = VehicleStatus.IN_USE;
        this.hub = null;
    }

    /** Holds the scooter for an employee (R5); it stays at its hub. */
    public void reserve() {
        requireBookable();
        this.status = VehicleStatus.RESERVED;
    }

    /** The reservation ended (R6, or the trip is starting). A scooter sent to maintenance meanwhile stays there. */
    public void releaseReservation() {
        if (status == VehicleStatus.RESERVED) {
            this.status = VehicleStatus.AVAILABLE;
        }
    }

    private void requireBookable() {
        if (status != VehicleStatus.AVAILABLE) {
            throw new BusinessRuleException("scooter not available");
        }
        if (batteryLevel < MIN_BATTERY_TO_BOOK) {
            throw new BusinessRuleException("battery below 20 %");
        }
    }

    /** Ends the ride: the scooter is docked, AVAILABLE, at the destination (which must have a free slot). */
    public void endRideAt(Hub destination) {
        if (status != VehicleStatus.IN_USE) {
            throw new IllegalStateException("scooter " + code + " is not in use");
        }
        this.status = VehicleStatus.AVAILABLE;
        this.hub = destination;
    }

}
