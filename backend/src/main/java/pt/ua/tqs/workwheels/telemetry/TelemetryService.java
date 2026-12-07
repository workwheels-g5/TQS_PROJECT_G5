package pt.ua.tqs.workwheels.telemetry;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.time.Clock;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.tqs.workwheels.maintenance.MaintenanceService;
import pt.ua.tqs.workwheels.vehicle.Vehicle;
import pt.ua.tqs.workwheels.vehicle.VehicleRepository;

/**
 * Reflects telemetry in the scooter state (battery, lock, position, speed) and sends scooters with a critical
 * battery or a reported fault to maintenance (R10).
 */
@Service
public class TelemetryService implements TelemetryPort {

    /** SLO4: time from publication to scooter state updated. */
    static final String LAG_METRIC = "workwheels.telemetry.lag";

    static final String CRITICAL_BATTERY_REASON = "CRITICAL_BATTERY";

    private static final Logger log = LoggerFactory.getLogger(TelemetryService.class);

    private final VehicleRepository vehicles;
    private final MaintenanceService maintenance;
    private final Clock clock;
    private final Timer lag;

    public TelemetryService(VehicleRepository vehicles, MaintenanceService maintenance, MeterRegistry meters,
            Clock clock) {
        this.vehicles = vehicles;
        this.maintenance = maintenance;
        this.clock = clock;
        this.lag = Timer.builder(LAG_METRIC)
                .description("Time from telemetry publication to scooter state updated (SLO4)")
                .register(meters);
    }

    @Override
    @Transactional
    public void receive(TelemetryReading reading) {
        vehicles.findByCode(reading.vehicleCode()).ifPresentOrElse(
                vehicle -> apply(vehicle, reading),
                () -> log.warn("Telemetry for unknown scooter {} ignored", reading.vehicleCode()));
    }

    @Override
    @Transactional
    public void receiveFault(FaultEvent event) {
        if (!event.isFault()) {
            log.debug("Event {} of {} ignored", event.type(), event.vehicleCode());
            return;
        }
        vehicles.findByCode(event.vehicleCode()).ifPresentOrElse(
                vehicle -> maintenance.openAutomaticTicket(vehicle, "FAULT " + event.code(), event.timestamp()),
                () -> log.warn("Fault for unknown scooter {} ignored", event.vehicleCode()));
    }

    private void apply(Vehicle vehicle, TelemetryReading reading) {
        Double lat = reading.position() == null ? null : reading.position().lat();
        Double lon = reading.position() == null ? null : reading.position().lon();
        boolean applied = vehicle.recordTelemetry(reading.timestamp(), reading.batteryLevel(), reading.locked(),
                lat, lon, reading.speedKmh());
        if (!applied) {
            log.debug("Out-of-order telemetry for {} at {} ignored", reading.vehicleCode(), reading.timestamp());
            return;
        }
        if (vehicle.hasCriticalBattery()) {
            maintenance.openAutomaticTicket(vehicle, CRITICAL_BATTERY_REASON, reading.timestamp());
        }
        Duration sincePublication = Duration.between(reading.timestamp(), clock.instant());
        lag.record(sincePublication.isNegative() ? Duration.ZERO : sincePublication);
    }
}
