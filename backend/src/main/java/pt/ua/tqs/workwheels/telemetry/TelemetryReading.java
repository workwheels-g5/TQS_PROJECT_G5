package pt.ua.tqs.workwheels.telemetry;

import java.time.Instant;

/** One telemetry message of a scooter (contract in simulator/README.md). */
public record TelemetryReading(
        String vehicleCode,
        Instant timestamp,
        int batteryLevel,
        String hubCode,
        Position position,
        boolean locked,
        double speedKmh) {

    public record Position(double lat, double lon) {
    }

    public TelemetryReading {
        if (vehicleCode == null || vehicleCode.isBlank()) {
            throw new IllegalArgumentException("vehicleCode is required");
        }
        if (timestamp == null) {
            throw new IllegalArgumentException("timestamp is required");
        }
        if (batteryLevel < 0 || batteryLevel > 100) {
            throw new IllegalArgumentException("batteryLevel must be between 0 and 100: " + batteryLevel);
        }
        if (speedKmh < 0) {
            throw new IllegalArgumentException("speedKmh must not be negative: " + speedKmh);
        }
    }
}
