package pt.ua.tqs.workwheels.telemetry;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.tqs.workwheels.vehicle.Vehicle;
import pt.ua.tqs.workwheels.vehicle.VehicleRepository;

/** Reflects telemetry in the scooter state (battery, lock, position, speed). */
@Service
public class TelemetryService implements TelemetryPort {

    private static final Logger log = LoggerFactory.getLogger(TelemetryService.class);

    private final VehicleRepository vehicles;

    public TelemetryService(VehicleRepository vehicles) {
        this.vehicles = vehicles;
    }

    @Override
    @Transactional
    public void receive(TelemetryReading reading) {
        vehicles.findByCode(reading.vehicleCode()).ifPresentOrElse(
                vehicle -> apply(vehicle, reading),
                () -> log.warn("Telemetry for unknown scooter {} ignored", reading.vehicleCode()));
    }

    private static void apply(Vehicle vehicle, TelemetryReading reading) {
        Double lat = reading.position() == null ? null : reading.position().lat();
        Double lon = reading.position() == null ? null : reading.position().lon();
        boolean applied = vehicle.recordTelemetry(reading.timestamp(), reading.batteryLevel(), reading.locked(),
                lat, lon, reading.speedKmh());
        if (!applied) {
            log.debug("Out-of-order telemetry for {} at {} ignored", reading.vehicleCode(), reading.timestamp());
        }
    }
}
