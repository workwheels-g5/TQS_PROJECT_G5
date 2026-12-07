package pt.ua.tqs.workwheels.telemetry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.awaitility.core.ThrowingRunnable;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import pt.ua.tqs.workwheels.TestcontainersConfiguration;
import pt.ua.tqs.workwheels.vehicle.Vehicle;
import pt.ua.tqs.workwheels.vehicle.VehicleRepository;
import pt.ua.tqs.workwheels.vehicle.VehicleStatus;

/** Telemetry published to a real Mosquitto broker reaches the scooter state in PostgreSQL. */
@SpringBootTest(properties = "workwheels.mqtt.enabled=true")
@Import(TestcontainersConfiguration.class)
@Testcontainers
class MqttTelemetryIT {

    private static final int MQTT_PORT = 1883;

    @Container
    static final GenericContainer<?> MOSQUITTO = new GenericContainer<>(DockerImageName.parse("eclipse-mosquitto:2"))
            .withCommand("mosquitto", "-c", "/mosquitto-no-auth.conf")
            .withExposedPorts(MQTT_PORT);

    @DynamicPropertySource
    static void brokerUrl(DynamicPropertyRegistry registry) {
        registry.add("workwheels.mqtt.url",
                () -> "tcp://" + MOSQUITTO.getHost() + ":" + MOSQUITTO.getMappedPort(MQTT_PORT));
    }

    @Autowired
    private VehicleRepository vehicles;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void oneScooterAtWarehouseA() {
        jdbc.execute("DELETE FROM maintenance_ticket");
        jdbc.execute("DELETE FROM vehicle");
        jdbc.update("INSERT INTO vehicle (code, hub_id, status, battery_level) "
                + "SELECT 'SC-001', id, 'AVAILABLE', 100 FROM hub WHERE code = 'WH-A'");
    }

    @Test
    void lowBatteryTelemetryMakesTheScooterNotBookable() throws Exception {
        publish("""
                {"vehicleCode":"SC-001","timestamp":"2026-12-01T09:15:00Z","batteryLevel":15,"hubCode":"WH-A",
                 "position":{"lat":40.6301,"lon":-8.6577},"locked":true,"speedKmh":0.0}
                """);

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            Vehicle scooter = vehicles.findByCode("SC-001").orElseThrow();
            assertThat(scooter.getBatteryLevel()).isEqualTo(15);
            assertThat(scooter.isBookable()).isFalse();
        });
    }

    @Test
    void faultEventOpensAMaintenanceTicket() throws Exception {
        publish("workwheels/vehicles/SC-001/events", """
                {"vehicleCode":"SC-001","timestamp":"2026-12-01T09:16:00Z","type":"FAULT","code":"BRAKE_SENSOR"}
                """, () -> assertThat(openTickets()).isEqualTo(1));

        assertThat(vehicles.findByCode("SC-001").orElseThrow().getStatus()).isEqualTo(VehicleStatus.MAINTENANCE);
    }

    private Integer openTickets() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM maintenance_ticket WHERE status = 'OPEN'", Integer.class);
    }

    private void publish(String payload) throws Exception {
        publish("workwheels/vehicles/SC-001/telemetry", payload,
                () -> assertThat(vehicles.findByCode("SC-001").orElseThrow().getLastTelemetryAt()).isNotNull());
    }

    /**
     * Publishes as the simulator would and retries until {@code received} holds, because the backend may not have
     * subscribed yet (retained messages would leak between tests). Retries are harmless: duplicates are ignored.
     */
    private void publish(String topic, String payload, ThrowingRunnable received) throws Exception {
        String url = "tcp://" + MOSQUITTO.getHost() + ":" + MOSQUITTO.getMappedPort(MQTT_PORT);
        try (MqttClient simulator = new MqttClient(url, "test-simulator", new MemoryPersistence())) {
            simulator.connect();
            MqttMessage message = new MqttMessage(payload.getBytes(StandardCharsets.UTF_8));
            message.setQos(1);
            await().atMost(Duration.ofSeconds(15)).pollInterval(Duration.ofMillis(500)).untilAsserted(() -> {
                simulator.publish(topic, message);
                received.run();
            });
            simulator.disconnect();
        }
    }
}
