package pt.ua.tqs.workwheels.telemetry;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import org.mockito.junit.jupiter.MockitoExtension;

import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class MqttTelemetryAdapterTest {

    private static final String TOPIC = "workwheels/vehicles/SC-001/telemetry";
    private static final String EVENTS_TOPIC = "workwheels/vehicles/SC-001/events";

    @Mock
    private TelemetryPort telemetry;

    private MqttTelemetryAdapter adapter() {
        return new MqttTelemetryAdapter(
                telemetry,
                JsonMapper.builder().build(),
                new MqttProperties(
                        true,
                        "tcp://localhost:1883",
                        "test",
                        "workwheels/vehicles/+/telemetry",
                        "workwheels/vehicles/+/events"));
    }

    @Test
    void validMessageIsHandedToTheTelemetryPort() {
        adapter().handle(TOPIC, bytes("""
                {"vehicleCode":"SC-001","timestamp":"2026-11-20T09:15:00Z","batteryLevel":64,"hubCode":"WH-A",
                 "position":{"lat":40.6301,"lon":-8.6577},"locked":true,"speedKmh":0.0}
                """));

        ArgumentCaptor<TelemetryReading> captor = ArgumentCaptor.forClass(TelemetryReading.class);
        verify(telemetry).receive(captor.capture());
        TelemetryReading reading = captor.getValue();
        assertThat(reading.vehicleCode()).isEqualTo("SC-001");
        assertThat(reading.timestamp()).isEqualTo(Instant.parse("2026-11-20T09:15:00Z"));
        assertThat(reading.batteryLevel()).isEqualTo(64);
        assertThat(reading.position()).isEqualTo(new TelemetryReading.Position(40.6301, -8.6577));
    }

    @Test
    void malformedJsonIsDropped() {
        adapter().handle(TOPIC, bytes("{not json"));

        verify(telemetry, never()).receive(any());
    }

    @Test
    void messageWithInvalidBatteryIsDropped() {
        adapter().handle(TOPIC, bytes("""
                {"vehicleCode":"SC-001","timestamp":"2026-11-20T09:15:00Z","batteryLevel":140,"locked":true,"speedKmh":0.0}
                """));

        verify(telemetry, never()).receive(any());
    }

    @Test
    void validFaultEventIsHandedToTheTelemetryPort() {
        adapter().handle(EVENTS_TOPIC, bytes("""
                {
                    "vehicleCode": "SC-001",
                    "timestamp": "2026-12-08T01:00:00Z",
                    "type": "FAULT",
                    "code": "BRAKE_SENSOR"
                }
                """));

        verify(telemetry).receiveFault(new FaultEvent(
                "SC-001",
                Instant.parse("2026-12-08T01:00:00Z"),
                "FAULT",
                "BRAKE_SENSOR"));
    }

    @Test
    void invalidEventTypeIsDropped() {
        adapter().handle(EVENTS_TOPIC, bytes("""
                {
                    "vehicleCode": "SC-001",
                    "timestamp": "2026-12-08T01:00:00Z",
                    "type": "UNKNOWN",
                    "code": "BRAKE_SENSOR"
                }
                """));

        verify(telemetry, never()).receiveFault(any());
    }

    @Test
    void faultEventWithoutCodeIsDropped() {
        adapter().handle(EVENTS_TOPIC, bytes("""
                {
                    "vehicleCode": "SC-001",
                    "timestamp": "2026-12-08T01:00:00Z",
                    "type": "FAULT"
                }
                """));

        verify(telemetry, never()).receiveFault(any());
    }

    @Test
    void unknownTopicIsIgnored() {
        adapter().handle(
                "workwheels/vehicles/SC-001/unknown",
                bytes("{}"));

        verifyNoInteractions(telemetry);
    }

    @Test
    void malformedFaultEventIsDropped() {
        adapter().handle(EVENTS_TOPIC, bytes("{not json"));

        verifyNoInteractions(telemetry);
    }

    @Test
    void faultEventWithoutTimestampIsDropped() {
        adapter().handle(EVENTS_TOPIC, bytes("""
                {
                    "vehicleCode": "SC-001",
                    "type": "FAULT",
                    "code": "BRAKE_SENSOR"
                }
                """));

        verifyNoInteractions(telemetry);
    }

    @Test
    void faultEventWithOversizedCodeIsDropped() {
        String faultCode = "A".repeat(101);

        adapter().handle(EVENTS_TOPIC, bytes("""
                {
                    "vehicleCode": "SC-001",
                    "timestamp": "2026-12-08T01:00:00Z",
                    "type": "FAULT",
                    "code": "%s"
                }
                """.formatted(faultCode)));

        verifyNoInteractions(telemetry);
    }

    @Test
    void faultEventWithMaximumCodeLengthIsAccepted() {
        String faultCode = "A".repeat(100);

        adapter().handle(EVENTS_TOPIC, bytes("""
                {
                    "vehicleCode": "SC-001",
                    "timestamp": "2026-12-08T01:00:00Z",
                    "type": "FAULT",
                    "code": "%s"
                }
                """.formatted(faultCode)));

        verify(telemetry).receiveFault(new FaultEvent(
                "SC-001",
                Instant.parse("2026-12-08T01:00:00Z"),
                "FAULT",
                faultCode));
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }
}
