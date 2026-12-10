package pt.ua.tqs.workwheels.telemetry;

import java.time.Instant;

public record FaultEvent(
        String vehicleCode,
        Instant timestamp,
        String type,
        String code
) {

    private static final int MAX_FAULT_CODE_LENGTH = 100;

    public FaultEvent {
        if (vehicleCode == null || vehicleCode.isBlank()) {
            throw new IllegalArgumentException("Invalid vehicle code");
        }
        if (timestamp == null) {
            throw new IllegalArgumentException("Missing timestamp");
        }
        if (!"FAULT".equals(type)) {
            throw new IllegalArgumentException("Invalid event type");
        }
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Missing fault code");
        }
        if (code.length() > MAX_FAULT_CODE_LENGTH) {
            throw new IllegalArgumentException("Fault code exceeds 100 characters");
        }
    }
}
