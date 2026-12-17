package pt.ua.tqs.workwheels.trip;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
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
import pt.ua.tqs.workwheels.MutableClock;
import pt.ua.tqs.workwheels.TestClockConfiguration;
import pt.ua.tqs.workwheels.TestcontainersConfiguration;

/** Full stack on PostgreSQL. The expiry job only runs when a test calls it, see config/application.properties. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, TestClockConfiguration.class})
class ReservationApiIT {

    private static final String INES = "ines@altamar.example";
    private static final String RUI = "rui@altamar.example";
    private static final String PASSWORD = "s3cret-pass";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    @Autowired
    private ReservationExpiryJob expiryJob;

    private long first;
    private long second;
    /** Authorization header of each colleague. Logged in during setup, so no BCrypt delays the concurrent tests. */
    private final Map<String, String> tokens = new HashMap<>();

    @BeforeEach
    void twoScootersAndTwoColleagues() throws Exception {
        clock.reset();
        for (String table : List.of("reservation", "trip", "maintenance_ticket", "vehicle", "employee")) {
            jdbc.execute("DELETE FROM " + table);
        }
        jdbc.update("DELETE FROM department_quota WHERE department <> 'Logística'");
        first = addScooter("SC-001");
        second = addScooter("SC-002");
        addEmployee(INES, "Segurança");
        addEmployee(RUI, "segurança");
        // Same account: the token carries the email in lower case.
        tokens.put("INES@altamar.example", login("INES@altamar.example"));
    }

    @Test
    void aReservedScooterIsRiddenByTheEmployeeWhoReservedIt() throws Exception {
        String location = reserve(INES, first).andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
        assertThat(scooterStatus(first)).isEqualTo("RESERVED");

        startTrip(INES, first).andExpect(status().isCreated()).andExpect(jsonPath("$.startHubCode").value("GATE"));

        assertThat(scooterStatus(first)).isEqualTo("IN_USE");
        mvc.perform(get(location).header(AUTHORIZATION, tokens.get(INES))).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FULFILLED"));
    }

    @Test
    void aReservedScooterCannotBeReservedOrRiddenBySomeoneElse() throws Exception {
        reserve(INES, first).andExpect(status().isCreated());

        assertRefused(reserve(RUI, first), "scooter not available");
        assertRefused(startTrip(RUI, first), "scooter not available");
        assertThat(scooterStatus(first)).isEqualTo("RESERVED");
    }

    @Test
    void anEmployeeHasOnlyOneReservationOrTripWhateverTheCaseOfTheEmail() throws Exception {
        reserve(INES, first).andExpect(status().isCreated());
        assertRefused(reserve("INES@altamar.example", second), "employee already has an active reservation");
        assertRefused(startTrip(INES, second), "employee already has an active reservation");

        startTrip(INES, first).andExpect(status().isCreated());
        assertRefused(reserve(INES, second), "employee already has an active trip");
        assertThat(scooterStatus(second)).isEqualTo("AVAILABLE");
    }

    @Test
    void theJobOnlyExpiresReservationsOverTenMinutes() throws Exception {
        reserve(INES, first).andExpect(status().isCreated());
        clock.setInstant(MutableClock.DEFAULT_NOW.plusSeconds(1));
        reserve(RUI, second).andExpect(status().isCreated());

        clock.setInstant(MutableClock.DEFAULT_NOW.plus(Duration.ofMinutes(10)).plusSeconds(1));
        expiryJob.expireOverdueReservations();

        assertThat(scooterStatus(first)).isEqualTo("AVAILABLE");
        assertThat(scooterStatus(second)).isEqualTo("RESERVED");
        reserve(INES, first).andExpect(status().isCreated());
    }

    @Test
    void anOverdueReservationCannotStartATripEvenBeforeTheJobRuns() throws Exception {
        reserve(INES, first).andExpect(status().isCreated());
        clock.setInstant(MutableClock.DEFAULT_NOW.plus(Duration.ofMinutes(10)).plusSeconds(1));

        assertRefused(startTrip(INES, first), "reservation expired");
    }

    @Test
    void theQuotaCountsReservationsAndTripsOfTheWholeDepartment() throws Exception {
        setQuota(1);
        reserve(RUI, first).andExpect(status().isCreated());
        assertRefused(reserve(INES, second), "department quota");

        startTrip(RUI, first).andExpect(status().isCreated());
        assertRefused(reserve(INES, second), "department quota");
        assertRefused(startTrip(INES, second), "department quota");
        assertThat(scooterStatus(second)).isEqualTo("AVAILABLE");
    }

    @Test
    void twoColleaguesCannotBothTakeTheLastPlaceInTheQuota() throws Exception {
        setQuota(1);

        assertThat(together(() -> reserve(INES, first), () -> reserve(RUI, second)))
                .containsExactlyInAnyOrder(201, 409);
    }

    @Test
    void theSameScooterCannotBeReservedTwiceAtOnce() throws Exception {
        assertThat(together(() -> reserve(INES, first), () -> reserve(RUI, first)))
                .containsExactlyInAnyOrder(201, 409);
    }

    @Test
    void anEmployeeCannotReserveAndStartATripOnAnotherScooterAtOnce() throws Exception {
        assertThat(together(() -> reserve(INES, first), () -> startTrip(INES, second)))
                .containsExactlyInAnyOrder(201, 409);
    }

    @Test
    void unknownReservationIs404() throws Exception {
        mvc.perform(get("/api/reservations/999999").header(AUTHORIZATION, tokens.get(INES)))
                .andExpect(status().isNotFound());
    }

    @Test
    void aReservationOfAColleagueCannotBeRead() throws Exception {
        String location = reserve(INES, first).andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(get(location).header(AUTHORIZATION, tokens.get(RUI)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("not your reservation"));
    }

    @Test
    void onlyTheEmployeeWhoReservedFindsTheActiveReservationUntilItExpires() throws Exception {
        assertNoActiveReservation(INES);
        reserve(INES, first).andExpect(status().isCreated());

        active(INES).andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicleCode").value("SC-001"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        assertNoActiveReservation(RUI);

        clock.setInstant(MutableClock.DEFAULT_NOW.plus(Duration.ofMinutes(10)).plusSeconds(1));
        expiryJob.expireOverdueReservations();
        assertNoActiveReservation(INES);
    }

    @Test
    void aCancelledReservationFreesTheScooterTheEmployeeAndTheQuota() throws Exception {
        setQuota(1);
        String location = reservationOfInes();

        cancel(RUI, location).andExpect(status().isForbidden());
        assertThat(scooterStatus(first)).isEqualTo("RESERVED");

        cancel(INES, location).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        assertThat(scooterStatus(first)).isEqualTo("AVAILABLE");
        assertNoActiveReservation(INES);
        assertRefused(cancel(INES, location), "reservation not active");

        reserve(RUI, first).andExpect(status().isCreated());
    }

    @Test
    void cancellingAndStartingTheTripAtOnceNeverLeavesTheScooterInBetween() throws Exception {
        String location = reservationOfInes();

        List<Integer> statuses = together(() -> cancel(INES, location), () -> startTrip(INES, first));

        // Either the trip wins (cancel refused) or the cancellation does, and then the trip starts without reservation.
        assertThat(statuses.get(0)).isIn(200, 409);
        assertThat(statuses.get(1)).isEqualTo(201);
        assertThat(scooterStatus(first)).isEqualTo("IN_USE");
    }

    @Test
    void reservationsStopAtQuarterPastSevenButTripsDoNot() throws Exception {
        clock.setInstant(MutableClock.DEFAULT_NOW.plus(Duration.ofHours(9)).plus(Duration.ofMinutes(16)));
        tokens.put(INES, login(INES));

        assertRefused(reserve(INES, first), "reservations only until 19:15");
        startTrip(INES, first).andExpect(status().isCreated());
    }

    private String reservationOfInes() throws Exception {
        return reserve(INES, first).andExpect(status().isCreated()).andReturn().getResponse().getHeader("Location");
    }

    private ResultActions cancel(String email, String location) throws Exception {
        return mvc.perform(post(location + "/cancel").header(AUTHORIZATION, tokens.get(email)));
    }

    private ResultActions active(String email) throws Exception {
        return mvc.perform(get("/api/reservations/active").header(AUTHORIZATION, tokens.get(email)));
    }

    private void assertNoActiveReservation(String email) throws Exception {
        active(email).andExpect(status().isNoContent());
    }

    private List<Integer> together(Callable<ResultActions> one, Callable<ResultActions> other) throws Exception {
        var executor = Executors.newFixedThreadPool(2);
        try {
            List<Integer> statuses = new ArrayList<>();
            for (Future<ResultActions> result : executor.invokeAll(List.of(one, other), 20, TimeUnit.SECONDS)) {
                statuses.add(result.get().andReturn().getResponse().getStatus());
            }
            return statuses;
        } finally {
            executor.shutdownNow();
        }
    }

    private static void assertRefused(ResultActions result, String reason) throws Exception {
        result.andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value(reason));
    }

    private ResultActions reserve(String email, long vehicleId) throws Exception {
        return mvc.perform(post("/api/reservations").header(AUTHORIZATION, tokens.get(email))
                .contentType(MediaType.APPLICATION_JSON).content("{\"vehicleId\": %d}".formatted(vehicleId)));
    }

    private ResultActions startTrip(String email, long vehicleId) throws Exception {
        return mvc.perform(post("/api/trips").header(AUTHORIZATION, tokens.get(email))
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"vehicleId": %d, "checklistConfirmed": true}""".formatted(vehicleId)));
    }

    private void setQuota(int max) {
        jdbc.update("INSERT INTO department_quota (department, max_scooters) VALUES ('Segurança', ?)", max);
    }

    private long addScooter(String code) {
        return jdbc.queryForObject("INSERT INTO vehicle (code, hub_id, status, battery_level) "
                + "SELECT ?, id, 'AVAILABLE', 80 FROM hub WHERE code = 'GATE' RETURNING id", Long.class, code);
    }

    /** Registers the account through the API and logs in, as in TripApiIT. */
    private void addEmployee(String email, String department) throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test\",\"email\":\"%s\",\"password\":\"%s\",\"department\":\"%s\"}"
                                .formatted(email, PASSWORD, department)))
                .andExpect(status().isCreated());
        tokens.put(email, login(email));
    }

    private String login(String email) throws Exception {
        String json = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.<String>read(json, "$.token");
    }

    private String scooterStatus(long id) {
        return jdbc.queryForObject("SELECT status FROM vehicle WHERE id = ?", String.class, id);
    }
}
