package pt.ua.tqs.workwheels.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.jayway.jsonpath.JsonPath;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import pt.ua.tqs.workwheels.MutableClock;

/** Steps for starting and ending trips (SCRUM-31), driven through the REST API. */
public class TripSteps {

    private static final String EMPLOYEE = "ana@altamar.example";
    private static final ZoneId LISBON = ZoneId.of("Europe/Lisbon");

    private final MockMvc mvc;
    private final JdbcTemplate jdbc;
    private final MutableClock clock;
    private final ScenarioState state;

    private long scooterId;
    private String tripLocation;

    public TripSteps(MockMvc mvc, JdbcTemplate jdbc, MutableClock clock, ScenarioState state) {
        this.mvc = mvc;
        this.jdbc = jdbc;
        this.clock = clock;
        this.state = state;
    }

    /** Every scenario starts on a weekday at 10:00, inside the operating hours. */
    @Before
    public void insideOperatingHours() {
        clock.reset();
    }

    @Given("an available scooter at hub {string} with {int} % battery")
    public void anAvailableScooterAtHub(String hubName, int battery) {
        jdbc.update("INSERT INTO vehicle (code, hub_id, status, battery_level) "
                + "SELECT 'SC-001', id, 'AVAILABLE', ? FROM hub WHERE name = ?", battery, hubName);
        scooterId = jdbc.queryForObject("SELECT id FROM vehicle WHERE code = 'SC-001'", Long.class);
    }

    @Given("it is {int}:{int}")
    public void itIs(int hour, int minute) {
        ZonedDateTime today = ZonedDateTime.ofInstant(MutableClock.DEFAULT_NOW, LISBON);
        clock.setInstant(today.with(LocalTime.of(hour, minute)).toInstant());
    }

    @Given("the destination hub is full")
    public void theDestinationHubIsFull() throws Exception {
        start(true);
        assertThat(state.lastResponse.getResponse().getStatus()).isEqualTo(HttpStatus.CREATED.value());
        tripLocation = state.lastResponse.getResponse().getHeader("Location");
        jdbc.update("UPDATE hub SET capacity = 2 WHERE code = 'GATE'");
        for (String code : List.of("SC-901", "SC-902")) {
            jdbc.update("INSERT INTO vehicle (code, hub_id, status, battery_level) "
                    + "SELECT ?, id, 'AVAILABLE', 100 FROM hub WHERE code = 'GATE'", code);
        }
    }

    @When("I start a trip without confirming the checklist")
    public void iStartATripWithoutConfirmingTheChecklist() throws Exception {
        start(false);
    }

    @When("I try to start a trip")
    public void iTryToStartATrip() throws Exception {
        start(true);
    }

    @When("I start a trip confirming the checklist")
    public void iStartATripConfirmingTheChecklist() throws Exception {
        start(true);
        assertThat(state.lastResponse.getResponse().getStatus()).isEqualTo(HttpStatus.CREATED.value());
        tripLocation = state.lastResponse.getResponse().getHeader("Location");
    }

    @When("I try to end the trip")
    public void iTryToEndTheTrip() throws Exception {
        endAt("GATE");
    }

    @When("I end the trip at hub {string}")
    public void iEndTheTripAtHub(String hubName) throws Exception {
        endAt(jdbc.queryForObject("SELECT code FROM hub WHERE name = ?", String.class, hubName));
    }

    @Then("the trip does not start")
    public void theTripDoesNotStart() throws Exception {
        assertThat(state.lastResponse.getResponse().getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(JsonPath.<String>read(body(), "$.detail")).isEqualTo("safety checklist not confirmed");
        assertNoTripAndScooterStillAvailable();
    }

    @Then("it is rejected")
    public void itIsRejected() throws Exception {
        assertThat(state.lastResponse.getResponse().getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(JsonPath.<String>read(body(), "$.detail")).isEqualTo("outside operating hours (07:00-20:00)");
        assertNoTripAndScooterStillAvailable();
    }

    @Then("I see the nearest hubs with free space")
    public void iSeeTheNearestHubsWithFreeSpace() throws Exception {
        assertThat(state.lastResponse.getResponse().getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(JsonPath.<String>read(body(), "$.detail")).isEqualTo("hub full");
        List<String> codes = JsonPath.read(body(), "$.nearestHubs[*].code");
        assertThat(codes).containsExactly("ADMIN", "WH-A", "WH-B");
        List<Integer> freeSlots = JsonPath.read(body(), "$.nearestHubs[*].freeSlots");
        assertThat(freeSlots).allSatisfy(free -> assertThat(free).isPositive());
    }

    @Then("the scooter is AVAILABLE at hub {string}")
    public void theScooterIsAvailableAtHub(String hubName) {
        assertThat(state.lastResponse.getResponse().getStatus()).isEqualTo(HttpStatus.OK.value());
        String where = jdbc.queryForObject("SELECT v.status || '@' || h.name FROM vehicle v "
                + "JOIN hub h ON h.id = v.hub_id WHERE v.id = ?", String.class, scooterId);
        assertThat(where).isEqualTo("AVAILABLE@" + hubName);
    }

    private void start(boolean checklistConfirmed) throws Exception {
        state.lastResponse = mvc.perform(post("/api/trips").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"employeeEmail": "%s", "vehicleId": %d, "checklistConfirmed": %b}"""
                                .formatted(EMPLOYEE, scooterId, checklistConfirmed)))
                .andReturn();
    }

    private void endAt(String hubCode) throws Exception {
        long hubId = jdbc.queryForObject("SELECT id FROM hub WHERE code = ?", Long.class, hubCode);
        state.lastResponse = mvc.perform(post(tripLocation + "/end").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hubId\": %d}".formatted(hubId)))
                .andReturn();
    }

    private void assertNoTripAndScooterStillAvailable() {
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM trip", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT status FROM vehicle WHERE id = ?", String.class, scooterId))
                .isEqualTo("AVAILABLE");
    }

    private String body() throws Exception {
        MvcResult result = state.lastResponse;
        return result.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
