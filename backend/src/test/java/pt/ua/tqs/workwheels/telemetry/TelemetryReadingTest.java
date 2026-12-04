package pt.ua.tqs.workwheels.telemetry;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class TelemetryReadingTest {

    private static final Instant NOW = Instant.parse("2026-12-01T09:00:00Z");

    @Test
    void rejectsBatteryAboveOneHundred() {
        assertThatThrownBy(() -> new TelemetryReading("SC-001", NOW, 101, null, null, true, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsNegativeBattery() {
        assertThatThrownBy(() -> new TelemetryReading("SC-001", NOW, -1, null, null, true, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsMissingVehicleCode() {
        assertThatThrownBy(() -> new TelemetryReading(" ", NOW, 50, null, null, true, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsMissingTimestamp() {
        assertThatThrownBy(() -> new TelemetryReading("SC-001", null, 50, null, null, true, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsNegativeSpeed() {
        assertThatThrownBy(() -> new TelemetryReading("SC-001", NOW, 50, null, null, true, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
