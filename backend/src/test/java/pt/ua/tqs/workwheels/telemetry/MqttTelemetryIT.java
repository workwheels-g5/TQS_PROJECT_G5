package pt.ua.tqs.workwheels.telemetry;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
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
    private TelemetryPort telemetry;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void oneScooterAtWarehouseA() {

        jdbc.execute("DELETE FROM trip");
        jdbc.execute("DELETE FROM maintenance_ticket");
        jdbc.execute("DELETE FROM reservation");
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
    void criticalBatteryCreatesMaintenanceTicket() throws Exception {
        publish("""
                {
                    "vehicleCode": "SC-001",
                    "timestamp": "2026-12-01T09:15:00Z",
                    "batteryLevel": 9,
                    "hubCode": "WH-A",
                    "locked": true,
                    "speedKmh": 0.0
                }
                """);

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            Vehicle scooter = vehicles.findByCode("SC-001").orElseThrow();

            assertThat(scooter.getStatus().name())
                    .isEqualTo("MAINTENANCE");

            Integer count = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM maintenance_ticket WHERE vehicle_id = ?",
                    Integer.class,
                    scooter.getId());

            assertThat(count).isEqualTo(1);
        });
    }

    @Test
    void criticalMaintenanceTicketHasFourHourSla() throws Exception {
        publish("""
                {
                    "vehicleCode": "SC-001",
                    "timestamp": "2026-12-01T09:15:00Z",
                    "batteryLevel": 9,
                    "hubCode": "WH-A",
                    "locked": true,
                    "speedKmh": 0.0
                }
                """);

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            Long slaHours = jdbc.queryForObject(
                    """
                    SELECT EXTRACT(EPOCH FROM (due_at - opened_at)) / 3600
                    FROM maintenance_ticket
                    """,
                    Long.class);

            assertThat(slaHours).isEqualTo(4L);
        });
    }

    @Test
    void faultEventCreatesMaintenanceTicket() throws Exception {
        String url = "tcp://" + MOSQUITTO.getHost()
                + ":" + MOSQUITTO.getMappedPort(MQTT_PORT);

        try (MqttClient simulator = new MqttClient(
                url, "fault-test-simulator", new MemoryPersistence())) {

            simulator.connect();

            String payload = """
                    {
                        "vehicleCode": "SC-001",
                        "timestamp": "2026-12-01T09:15:00Z",
                        "type": "FAULT",
                        "code": "BRAKE_SENSOR"
                    }
                    """;

            MqttMessage message = new MqttMessage(
                    payload.getBytes(StandardCharsets.UTF_8));

            message.setQos(1);

            await().atMost(Duration.ofSeconds(15))
                    .pollInterval(Duration.ofMillis(500))
                    .untilAsserted(() -> {
                        simulator.publish(
                                "workwheels/vehicles/SC-001/events",
                                message);

                        Vehicle scooter = vehicles
                                .findByCode("SC-001").orElseThrow();

                        assertThat(scooter.getStatus().name())
                                .isEqualTo("MAINTENANCE");

                        String reason = jdbc.queryForObject(
                                "SELECT reason FROM maintenance_ticket WHERE vehicle_id = ?",
                                String.class,
                                scooter.getId());

                        assertThat(reason).isEqualTo("BRAKE_SENSOR");
                    });

            simulator.disconnect();
        }
    }

    @Test
    void repeatedCriticalBatteryDoesNotCreateDuplicateTicket()
            throws Exception {

        publish("""
                {
                    "vehicleCode": "SC-001",
                    "timestamp": "2026-12-01T09:15:00Z",
                    "batteryLevel": 9,
                    "hubCode": "WH-A",
                    "locked": true,
                    "speedKmh": 0.0
                }
                """);

        publish("""
                {
                    "vehicleCode": "SC-001",
                    "timestamp": "2026-12-01T09:16:00Z",
                    "batteryLevel": 8,
                    "hubCode": "WH-A",
                    "locked": true,
                    "speedKmh": 0.0
                }
                """);

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            Vehicle scooter = vehicles.findByCode("SC-001")
                    .orElseThrow();

            assertThat(scooter.getBatteryLevel()).isEqualTo(8);

            Integer count = jdbc.queryForObject(
                    """
                    SELECT COUNT(*) FROM maintenance_ticket
                    WHERE vehicle_id = ? AND status = 'OPEN'
                    """,
                    Integer.class,
                    scooter.getId());

            assertThat(count).isEqualTo(1);
        });
    }

    @Test
    void concurrentEventsDoNotCreateDuplicateTickets() throws Exception {
        Instant timestamp = Instant.parse("2026-12-01T09:15:00Z");
        CountDownLatch start = new CountDownLatch(1);

        try (var executor = Executors.newFixedThreadPool(2)) {
            var batteryTask = executor.submit(() -> {
                start.await();

                telemetry.receive(new TelemetryReading(
                        "SC-001", timestamp, 9,
                        "WH-A", null, true, 0.0));

                return null;
            });

            var faultTask = executor.submit(() -> {
                start.await();

                telemetry.receiveFault(new FaultEvent(
                        "SC-001", timestamp,
                        "FAULT", "BRAKE_SENSOR"));

                return null;
            });

            start.countDown();

            batteryTask.get(15, TimeUnit.SECONDS);
            faultTask.get(15, TimeUnit.SECONDS);
        }

        Vehicle scooter = vehicles.findByCode("SC-001").orElseThrow();

        assertThat(scooter.getStatus().name())
                .isEqualTo("MAINTENANCE");

        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM maintenance_ticket "
                        + "WHERE vehicle_id = ? AND status = 'OPEN'",
                Integer.class,
                scooter.getId());

        assertThat(count).isEqualTo(1);
    }

    /** Publishes as the simulator would; retries until the backend has subscribed (retained would leak between tests). */
    private void publish(String payload) throws Exception {
        String url = "tcp://" + MOSQUITTO.getHost() + ":" + MOSQUITTO.getMappedPort(MQTT_PORT);
        try (MqttClient simulator = new MqttClient(url, "test-simulator", new MemoryPersistence())) {
            simulator.connect();
            MqttMessage message = new MqttMessage(payload.getBytes(StandardCharsets.UTF_8));
            message.setQos(1);
            await().atMost(Duration.ofSeconds(15)).pollInterval(Duration.ofMillis(500)).untilAsserted(() -> {
                simulator.publish("workwheels/vehicles/SC-001/telemetry", message);
                assertThat(vehicles.findByCode("SC-001").orElseThrow().getLastTelemetryAt()).isNotNull();
            });
            simulator.disconnect();
        }
    }
}
