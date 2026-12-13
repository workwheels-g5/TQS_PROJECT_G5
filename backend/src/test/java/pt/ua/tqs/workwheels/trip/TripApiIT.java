package pt.ua.tqs.workwheels.trip;

import com.jayway.jsonpath.JsonPath;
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
import pt.ua.tqs.workwheels.auth.Role;
import pt.ua.tqs.workwheels.telemetry.FaultEvent;
import pt.ua.tqs.workwheels.telemetry.TelemetryPort;

/** Full stack: HTTP -> service -> JPA -> Flyway-migrated PostgreSQL (Testcontainers), with a settable clock. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, TestClockConfiguration.class})
class TripApiIT {

    private static final String AUTHORIZATION = "Authorization";
    private static final String PASSWORD = "s3cret-pass";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    private long scooterId;
    private String ana;
    private String rui;

    @Autowired
    private TelemetryPort telemetry;

    @BeforeEach
    void oneScooterAtWarehouseA() throws Exception {
        clock.reset();

        jdbc.execute("DELETE FROM employee");
        ana = loggedIn("ana@altamar.example", Role.EMPLOYEE);
        rui = loggedIn("rui@altamar.example", Role.EMPLOYEE);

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
        jdbc.execute("DELETE FROM employee");
        jdbc.update("UPDATE hub SET capacity = 10 WHERE code = 'GATE'");
    }

    @Test
    void aTripStartsAtOneHubAndEndsAtAnother() throws Exception {
        String location = start(ana)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn().getResponse().getHeader("Location");
        assertThat(scooterStatus()).isEqualTo("IN_USE");

        clock.setInstant(MutableClock.DEFAULT_NOW.plusSeconds(420));
        mvc.perform(post(location + "/end").header(AUTHORIZATION, ana).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hubId\": %d}".formatted(hubId("PROD"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.endHubCode").value("PROD"))
                .andExpect(jsonPath("$.endedAt").value("2026-12-01T10:07:00Z"));

        assertThat(scooterStatus()).isEqualTo("AVAILABLE");
        assertThat(jdbc.queryForObject("SELECT h.code FROM vehicle v JOIN hub h ON h.id = v.hub_id "
                + "WHERE v.code = 'SC-001'", String.class)).isEqualTo("PROD");
        mvc.perform(get(location).header(AUTHORIZATION, ana)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void anEmployeeCannotHaveTwoActiveTrips() throws Exception {
        jdbc.update("INSERT INTO vehicle (code, hub_id, status, battery_level) "
                + "SELECT 'SC-002', id, 'AVAILABLE', 80 FROM hub WHERE code = 'WH-A'");
        start(ana).andExpect(status().isCreated());
        long secondScooter = jdbc.queryForObject("SELECT id FROM vehicle WHERE code = 'SC-002'", Long.class);

        mvc.perform(post("/api/trips").header(AUTHORIZATION, ana).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"vehicleId": %d, "checklistConfirmed": true}""".formatted(secondScooter)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("employee already has an active trip"));
    }

    @Test
    void aScooterInUseCannotBeTakenByAnotherEmployee() throws Exception {
        start(ana).andExpect(status().isCreated());

        start(rui)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("scooter not available"));
    }

    @Test
    void endingAtAFullHubSuggestsTheNearestHubsWithFreeSpace() throws Exception {
        String location = start(ana).andReturn().getResponse().getHeader("Location");
        jdbc.update("UPDATE hub SET capacity = 1 WHERE code = 'GATE'");
        jdbc.update("INSERT INTO vehicle (code, hub_id, status, battery_level) "
                + "SELECT 'SC-099', id, 'AVAILABLE', 80 FROM hub WHERE code = 'GATE'");

        mvc.perform(post(location + "/end").header(AUTHORIZATION, ana).contentType(MediaType.APPLICATION_JSON)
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
        // the token issued at 10:00 has expired by now: log in again at the new time
        ana = login("ana@altamar.example");

        start(ana)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("outside operating hours (07:00-20:00)"));
        assertThat(scooterStatus()).isEqualTo("AVAILABLE");
    }

    @Test
    void theTripBelongsToTheEmployeeOfTheTokenAndTheyCanFindItAgain() throws Exception {
        mvc.perform(get("/api/trips/active").header(AUTHORIZATION, ana)).andExpect(status().isNoContent());

        String location = start(ana).andExpect(status().isCreated())
                .andExpect(jsonPath("$.employeeEmail").value("ana@altamar.example"))
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(get("/api/trips/active").header(AUTHORIZATION, ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.vehicleCode").value("SC-001"));
        mvc.perform(get("/api/trips/active").header(AUTHORIZATION, rui)).andExpect(status().isNoContent());

        end(location, ana, "PROD").andExpect(status().isOk());
        mvc.perform(get("/api/trips/active").header(AUTHORIZATION, ana)).andExpect(status().isNoContent());
    }

    @Test
    void anotherEmployeeCannotEndOrReadTheTripAndItStaysActive() throws Exception {
        String location = start(ana).andReturn().getResponse().getHeader("Location");

        end(location, rui, "PROD")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("not your trip"));
        mvc.perform(get(location).header(AUTHORIZATION, rui))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("not your trip"));

        assertThat(scooterStatus()).isEqualTo("IN_USE");
        mvc.perform(get(location).header(AUTHORIZATION, ana)).andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void operatorsAndAdminsCanReadTheTripOfAnEmployeeButNotEndIt() throws Exception {
        String location = start(ana).andReturn().getResponse().getHeader("Location");
        String operator = loggedIn("operator@altamar.example", Role.OPERATOR);
        String admin = loggedIn("admin@altamar.example", Role.ADMIN);

        mvc.perform(get(location).header(AUTHORIZATION, operator))
                .andExpect(status().isOk()).andExpect(jsonPath("$.employeeEmail").value("ana@altamar.example"));
        mvc.perform(get(location).header(AUTHORIZATION, admin)).andExpect(status().isOk());
        end(location, operator, "PROD").andExpect(status().isForbidden());
        end(location, admin, "PROD").andExpect(status().isForbidden());
    }

    @Test
    void withoutATokenTheTripEndpointsAnswer401() throws Exception {
        String location = start(ana).andReturn().getResponse().getHeader("Location");

        mvc.perform(post("/api/trips").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vehicleId\": %d, \"checklistConfirmed\": true}".formatted(scooterId)))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(location + "/end").contentType(MediaType.APPLICATION_JSON).content("{\"hubId\": 1}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get(location)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/trips/active")).andExpect(status().isUnauthorized());
        assertThat(scooterStatus()).isEqualTo("IN_USE");
    }

    @Test
    void unknownTripIs404() throws Exception {
        mvc.perform(get("/api/trips/999999").header(AUTHORIZATION, ana)).andExpect(status().isNotFound());
    }

    private ResultActions start(String token) throws Exception {
        return mvc.perform(post("/api/trips").header(AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"vehicleId": %d, "checklistConfirmed": true}""".formatted(scooterId)));
    }

    private ResultActions end(String location, String token, String hubCode) throws Exception {
        return mvc.perform(post(location + "/end").header(AUTHORIZATION, token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"hubId\": %d}".formatted(hubId(hubCode))));
    }

    private String loggedIn(String email, Role role) throws Exception {
        String body = "{\"name\":\"Test\",\"email\":\"%s\",\"password\":\"%s\",\"department\":\"IT\"}"
                .formatted(email, PASSWORD);
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        // Setup only: roles above EMPLOYEE are given in the database, like the first admin on the VM.
        jdbc.update("UPDATE employee SET role = ? WHERE email = ?", role.name(), email);
        return login(email);
    }

    private String login(String email) throws Exception {
        String json = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.<String>read(json, "$.token");
    }

    private String scooterStatus() {
        return jdbc.queryForObject("SELECT status FROM vehicle WHERE code = 'SC-001'", String.class);
    }

    private long hubId(String code) {
        return jdbc.queryForObject("SELECT id FROM hub WHERE code = ?", Long.class, code);
    }


    @Test
    void aScooterWithAFaultEntersMaintenanceAfterTheTripEnds() throws Exception {
        String location = start(ana)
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
                        .header(AUTHORIZATION, ana)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hubId\": %d}".formatted(hubId("PROD"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        assertThat(scooterStatus()).isEqualTo("MAINTENANCE");
    }

    @Test
    void concurrentFaultAndTripEndLeaveScooterInMaintenance() throws Exception {
        String location = start(ana)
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
                                .header(AUTHORIZATION, ana)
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

            mvc.perform(get(location).header(AUTHORIZATION, ana))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("COMPLETED"));

        } finally {
            executor.shutdownNow();
        }
    }


}
