package pt.ua.tqs.workwheels.telemetry;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pt.ua.tqs.workwheels.maintenance.MaintenanceService;
import pt.ua.tqs.workwheels.vehicle.Vehicle;
import pt.ua.tqs.workwheels.vehicle.VehicleRepository;

/** Reflects telemetry in the scooter state (battery, lock, position, speed). */
@Service
public class TelemetryService implements TelemetryPort {

    private static final Logger log =
            LoggerFactory.getLogger(TelemetryService.class);

    private static final int CRITICAL_BATTERY_LEVEL = 10;

    private final VehicleRepository vehicles;
    private final MaintenanceService maintenance;

    public TelemetryService(
            VehicleRepository vehicles,
            MaintenanceService maintenance) {

        this.vehicles = vehicles;
        this.maintenance = maintenance;
    }

    @Override
    @Transactional
    public void receive(TelemetryReading reading) {
        vehicles.findByCodeForUpdate(reading.vehicleCode()).ifPresentOrElse(
                vehicle -> apply(vehicle, reading),
                () -> log.warn(
                        "Telemetry for unknown scooter {} ignored",
                        reading.vehicleCode()));
    }

    @Override
    @Transactional
    public void receiveFault(FaultEvent event) {
        vehicles.findByCodeForUpdate(event.vehicleCode()).ifPresentOrElse(
                vehicle -> maintenance.openCriticalTicket(
                        vehicle,
                        event.code(),
                        event.timestamp()),
                () -> log.warn(
                        "Fault event for unknown scooter {} ignored",
                        event.vehicleCode()));
    }

    private void apply(Vehicle vehicle, TelemetryReading reading) {
        Double lat = reading.position() == null
                ? null : reading.position().lat();

        Double lon = reading.position() == null
                ? null : reading.position().lon();

        boolean applied = vehicle.recordTelemetry(
                reading.timestamp(),
                reading.batteryLevel(),
                reading.locked(),
                lat,
                lon,
                reading.speedKmh());

        if (!applied) {
            log.debug(
                    "Out-of-order telemetry for {} at {} ignored",
                    reading.vehicleCode(),
                    reading.timestamp());
            return;
        }

        if (reading.batteryLevel() < CRITICAL_BATTERY_LEVEL) {
            maintenance.openCriticalTicket(
                    vehicle,
                    "LOW_BATTERY",
                    reading.timestamp());
        }
    }
}
