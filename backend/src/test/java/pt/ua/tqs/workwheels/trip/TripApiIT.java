package pt.ua.tqs.workwheels.trip;

import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import pt.ua.tqs.workwheels.MutableClock;
import pt.ua.tqs.workwheels.TestClockConfiguration;
import pt.ua.tqs.workwheels.TestcontainersConfiguration;
import pt.ua.tqs.workwheels.telemetry.FaultEvent;
import pt.ua.tqs.workwheels.telemetry.TelemetryPort;

/** Full stack: HTTP -> service -> JPA -> Flyway-migrated PostgreSQL (Testcontainers), with a settable clock. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, TestClockConfiguration.class})
class TripApiIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    private long scooterId;

    @Autowired
    private TelemetryPort telemetry;

    @BeforeEach
    void oneScooterAtWarehouseA() {
        clock.reset();

        jdbc.execute("DELETE FROM trip");
        jdbc.execute("DELETE FROM maintenance_ticket");
        jdbc.execute("DELETE FROM reservation");
        jdbc.execute("DELETE FROM vehicle");

        jdbc.update("UPDATE hub SET capacity = 10 WHERE code = 'GATE'");
        jdbc.update("INSERT INTO vehicle (code, hub_id, status, battery_level) "
                + "SELECT 'SC-001', id, 'AVAILABLE', 80 FROM hub WHERE code = 'WH-A'");

        scooterId = jdbc.queryForObject("SELECT id FROM vehicle WHERE code = 'SC-001'", Long.class);
    }


    @AfterEach
    void restoreTheGateCapacity() {
        jdbc.update("UPDATE hub SET capacity = 10 WHERE code = 'GATE'");
    }

    @Test
    void aTripStartsAtOneHubAndEndsAtAnother() throws Exception {
        String location = start("ana@altamar.example")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn().getResponse().getHeader("Location");
        assertThat(scooterStatus()).isEqualTo("IN_USE");

        clock.setInstant(MutableClock.DEFAULT_NOW.plusSeconds(420));
        mvc.perform(post(location + "/end").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hubId\": %d}".formatted(hubId("PROD"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.endHubCode").value("PROD"))
                .andExpect(jsonPath("$.endedAt").value("2026-12-01T10:07:00Z"));

        assertThat(scooterStatus()).isEqualTo("AVAILABLE");
        assertThat(jdbc.queryForObject("SELECT h.code FROM vehicle v JOIN hub h ON h.id = v.hub_id "
                + "WHERE v.code = 'SC-001'", String.class)).isEqualTo("PROD");
        mvc.perform(get(location)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void anEmployeeCannotHaveTwoActiveTripsWhateverTheCaseOfTheEmail() throws Exception {
        jdbc.update("INSERT INTO vehicle (code, hub_id, status, battery_level) "
                + "SELECT 'SC-002', id, 'AVAILABLE', 80 FROM hub WHERE code = 'WH-A'");
        start("ana@altamar.example").andExpect(status().isCreated());
        long secondScooter = jdbc.queryForObject("SELECT id FROM vehicle WHERE code = 'SC-002'", Long.class);

        mvc.perform(post("/api/trips").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"employeeEmail": "ANA@altamar.example", "vehicleId": %d, "checklistConfirmed": true}"""
                                .formatted(secondScooter)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("employee already has an active trip"));
    }

    @Test
    void aScooterInUseCannotBeTakenByAnotherEmployee() throws Exception {
        start("ana@altamar.example").andExpect(status().isCreated());

        start("rui@altamar.example")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("scooter not available"));
    }

    @Test
    void endingAtAFullHubSuggestsTheNearestHubsWithFreeSpace() throws Exception {
        String location = start("ana@altamar.example").andReturn().getResponse().getHeader("Location");
        jdbc.update("UPDATE hub SET capacity = 1 WHERE code = 'GATE'");
        jdbc.update("INSERT INTO vehicle (code, hub_id, status, battery_level) "
                + "SELECT 'SC-099', id, 'AVAILABLE', 80 FROM hub WHERE code = 'GATE'");

        mvc.perform(post(location + "/end").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hubId\": %d}".formatted(hubId("GATE"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("hub full"))
                .andExpect(jsonPath("$.nearestHubs.length()").value(3))
                .andExpect(jsonPath("$.nearestHubs[0].code").value("ADMIN"))
                .andExpect(jsonPath("$.nearestHubs[1].code").value("WH-A"))
                .andExpect(jsonPath("$.nearestHubs[2].code").value("WH-B"));
        assertThat(scooterStatus()).isEqualTo("IN_USE");
    }

    @Test
    void afterEightPmNoTripStarts() throws Exception {
        clock.setInstant(Instant.parse("2026-12-01T20:00:00Z"));

        start("ana@altamar.example")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("outside operating hours (07:00-20:00)"));
        assertThat(scooterStatus()).isEqualTo("AVAILABLE");
    }

    @Test
    void unknownTripIs404() throws Exception {
        mvc.perform(get("/api/trips/999999")).andExpect(status().isNotFound());
    }

    private ResultActions start(String email) throws Exception {
        return mvc.perform(post("/api/trips").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"employeeEmail": "%s", "vehicleId": %d, "checklistConfirmed": true}"""
                        .formatted(email, scooterId)));
    }

    private String scooterStatus() {
        return jdbc.queryForObject("SELECT status FROM vehicle WHERE code = 'SC-001'", String.class);
    }

    private long hubId(String code) {
        return jdbc.queryForObject("SELECT id FROM hub WHERE code = ?", Long.class, code);
    }


    @Test
    void aScooterWithAFaultEntersMaintenanceAfterTheTripEnds() throws Exception {
        String location = start("ana@altamar.example")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");

        assertThat(scooterStatus()).isEqualTo("IN_USE");

        clock.setInstant(MutableClock.DEFAULT_NOW.plusSeconds(120));

        telemetry.receiveFault(new FaultEvent(
                "SC-001",
                clock.instant(),
                "FAULT",
                "BRAKE_SENSOR"));

        assertThat(scooterStatus()).isEqualTo("IN_USE");

        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM maintenance_ticket "
                        + "WHERE vehicle_id = ? AND status = 'OPEN'",
                Long.class, scooterId)).isEqualTo(1L);

        clock.setInstant(MutableClock.DEFAULT_NOW.plusSeconds(420));

        mvc.perform(post(location + "/end")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hubId\": %d}".formatted(hubId("PROD"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        assertThat(scooterStatus()).isEqualTo("MAINTENANCE");
    }

    @Test
    void concurrentFaultAndTripEndLeaveScooterInMaintenance() throws Exception {
        String location = start("ana@altamar.example")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");

        assertThat(scooterStatus()).isEqualTo("IN_USE");

        clock.setInstant(MutableClock.DEFAULT_NOW.plusSeconds(420));

        long destinationId = hubId("PROD");
        Instant eventTime = clock.instant();

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch startSignal = new CountDownLatch(1);

        var executor = Executors.newFixedThreadPool(2);

        try {
            var faultTask = executor.submit(() -> {
                ready.countDown();
                startSignal.await();

                telemetry.receiveFault(new FaultEvent(
                        "SC-001",
                        eventTime,
                        "FAULT",
                        "BRAKE_SENSOR"));

                return null;
            });

            var endTask = executor.submit(() -> {
                ready.countDown();
                startSignal.await();

                mvc.perform(post(location + "/end")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"hubId\": %d}".formatted(destinationId)))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.status").value("COMPLETED"));

                return null;
            });

            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();

            startSignal.countDown();

            faultTask.get(10, TimeUnit.SECONDS);
            endTask.get(10, TimeUnit.SECONDS);

            assertThat(scooterStatus()).isEqualTo("MAINTENANCE");

            assertThat(jdbc.queryForObject(
                    "SELECT COUNT(*) FROM maintenance_ticket "
                            + "WHERE vehicle_id = ? AND status = 'OPEN'",
                    Long.class, scooterId)).isEqualTo(1L);

            mvc.perform(get(location))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("COMPLETED"));

        } finally {
            executor.shutdownNow();
        }
    }


}
