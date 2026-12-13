package pt.ua.tqs.workwheels.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.jayway.jsonpath.JsonPath;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import pt.ua.tqs.workwheels.MutableClock;
import pt.ua.tqs.workwheels.trip.ReservationExpiryJob;

/** Steps for reserving a scooter (SCRUM-30), driven through the REST API. */
public class ReservationSteps {

    private static final String ME = "ines@altamar.example";
    private static final String COLLEAGUE = "rui@altamar.example";
    private static final String DEPARTMENT = "Segurança";

    private final MockMvc mvc;
    private final JdbcTemplate jdbc;
    private final MutableClock clock;
    private final ScenarioState state;
    private final ReservationExpiryJob expiryJob;

    private long scooterId;

    public ReservationSteps(MockMvc mvc, JdbcTemplate jdbc, MutableClock clock, ScenarioState state,
            ReservationExpiryJob expiryJob) {
        this.mvc = mvc;
        this.jdbc = jdbc;
        this.clock = clock;
        this.state = state;
        this.expiryJob = expiryJob;
    }

    @Given("an available scooter with battery >= {int}%")
    public void anAvailableScooterWithBattery(int battery) {
        scooterId = addScooter("SC-001", battery);
    }

    @Given("I have no active reservation or trip")
    public void iHaveNoActiveReservationOrTrip() {
        addEmployee(ME);
        assertThat(jdbc.queryForObject("SELECT (SELECT COUNT(*) FROM reservation WHERE employee_email = ?) "
                + "+ (SELECT COUNT(*) FROM trip WHERE employee_email = ?)", Integer.class, ME, ME)).isZero();
    }

    @Given("a reservation made more than {int} minutes ago with no trip started")
    public void aReservationMadeMoreThanMinutesAgo(int minutes) throws Exception {
        scooterId = addScooter("SC-001", 80);
        reserve(ME, scooterId);
        assertThat(status()).isEqualTo(HttpStatus.CREATED.value());
        clock.setInstant(MutableClock.DEFAULT_NOW.plus(Duration.ofMinutes(minutes)).plusSeconds(1));
    }

    @Given("my department already has its maximum scooters in use")
    public void myDepartmentAlreadyHasItsMaximumScootersInUse() throws Exception {
        addEmployee(ME);
        addEmployee(COLLEAGUE);
        jdbc.update("INSERT INTO department_quota (department, max_scooters) VALUES (?, 1)", DEPARTMENT);
        long colleagueScooter = addScooter("SC-002", 80);
        mvc.perform(post("/api/trips").contentType(MediaType.APPLICATION_JSON).content("""
                {"employeeEmail": "%s", "vehicleId": %d, "checklistConfirmed": true}"""
                .formatted(COLLEAGUE, colleagueScooter)));
        assertThat(scooterStatus(colleagueScooter)).isEqualTo("IN_USE");
        scooterId = addScooter("SC-001", 80);
    }

    @When("I reserve it")
    public void iReserveIt() throws Exception {
        reserve(ME, scooterId);
    }

    @When("I try to reserve")
    public void iTryToReserve() throws Exception {
        reserve(ME, scooterId);
        assertThat(status()).isEqualTo(HttpStatus.CONFLICT.value());
        state.rejectionReason = JsonPath.read(body(), "$.detail");
        assertThat(scooterStatus(scooterId)).isEqualTo("AVAILABLE");
    }

    @Then("it is RESERVED for {int} minutes")
    public void itIsReservedForMinutes(int minutes) throws Exception {
        assertThat(status()).isEqualTo(HttpStatus.CREATED.value());
        assertThat(scooterStatus(scooterId)).isEqualTo("RESERVED");
        Instant reservedAt = Instant.parse(JsonPath.read(body(), "$.reservedAt"));
        Instant expiresAt = Instant.parse(JsonPath.read(body(), "$.expiresAt"));
        assertThat(Duration.between(reservedAt, expiresAt)).isEqualTo(Duration.ofMinutes(minutes));
    }

    /** Runs the expiry job now instead of waiting for its schedule. */
    @Then("the scooter returns to AVAILABLE")
    public void theScooterReturnsToAvailable() {
        expiryJob.expireOverdueReservations();
        assertThat(scooterStatus(scooterId)).isEqualTo("AVAILABLE");
    }

    private void reserve(String email, long vehicleId) throws Exception {
        state.lastResponse = mvc.perform(post("/api/reservations").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeeEmail\": \"%s\", \"vehicleId\": %d}".formatted(email, vehicleId)))
                .andReturn();
    }

    private long addScooter(String code, int battery) {
        return jdbc.queryForObject("INSERT INTO vehicle (code, hub_id, status, battery_level) "
                + "SELECT ?, id, 'AVAILABLE', ? FROM hub WHERE code = 'GATE' RETURNING id", Long.class, code, battery);
    }

    private void addEmployee(String email) {
        jdbc.update("INSERT INTO employee (name, email, password_hash, department, role) "
                + "VALUES ('Test', ?, 'not-a-hash', ?, 'EMPLOYEE')", email, DEPARTMENT);
    }

    private String scooterStatus(long id) {
        return jdbc.queryForObject("SELECT status FROM vehicle WHERE id = ?", String.class, id);
    }

    private int status() {
        return state.lastResponse.getResponse().getStatus();
    }

    private String body() throws Exception {
        return state.lastResponse.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
