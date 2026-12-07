package pt.ua.tqs.workwheels.telemetry;

import java.time.Instant;

/** One event reported by a scooter, such as a fault (contract in simulator/README.md). */
public record FaultEvent(String vehicleCode, Instant timestamp, String type, String code) {

    public static final String FAULT = "FAULT";

    public FaultEvent {
        if (vehicleCode == null || vehicleCode.isBlank()) {
            throw new IllegalArgumentException("vehicleCode is required");
        }
        if (timestamp == null) {
            throw new IllegalArgumentException("timestamp is required");
        }
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("type is required");
        }
    }

    public boolean isFault() {
        return FAULT.equals(type);
    }
}
