package pt.ua.tqs.workwheels.telemetry;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;

class FaultEventTest {

    private static final Instant TIMESTAMP =
            Instant.parse("2026-12-08T10:00:00Z");

    @Test
    void acceptsValidFaultEvent() {
        FaultEvent event = new FaultEvent(
                "SC-001", TIMESTAMP, "FAULT", "BRAKE_SENSOR");

        assertThat(event.vehicleCode()).isEqualTo("SC-001");
        assertThat(event.timestamp()).isEqualTo(TIMESTAMP);
        assertThat(event.type()).isEqualTo("FAULT");
        assertThat(event.code()).isEqualTo("BRAKE_SENSOR");
    }

    @Test
    void rejectsNullVehicleCode() {
        assertThatThrownBy(() ->
                new FaultEvent(null, TIMESTAMP, "FAULT", "BRAKE_SENSOR"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid vehicle code");
    }

    @Test
    void rejectsBlankVehicleCode() {
        assertThatThrownBy(() ->
                new FaultEvent(" ", TIMESTAMP, "FAULT", "BRAKE_SENSOR"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid vehicle code");
    }

    @Test
    void rejectsMissingTimestamp() {
        assertThatThrownBy(() ->
                new FaultEvent("SC-001", null, "FAULT", "BRAKE_SENSOR"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Missing timestamp");
    }

    @Test
    void rejectsInvalidEventType() {
        assertThatThrownBy(() ->
                new FaultEvent("SC-001", TIMESTAMP, "UNKNOWN", "BRAKE_SENSOR"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid event type");
    }

    @Test
    void rejectsNullFaultCode() {
        assertThatThrownBy(() ->
                new FaultEvent("SC-001", TIMESTAMP, "FAULT", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Missing fault code");
    }

    @Test
    void rejectsBlankFaultCode() {
        assertThatThrownBy(() ->
                new FaultEvent("SC-001", TIMESTAMP, "FAULT", " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Missing fault code");
    }
}
