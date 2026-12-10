package pt.ua.tqs.workwheels.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.jayway.jsonpath.JsonPath;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/** Steps for seeing the scooters an employee can take at a hub (SCRUM-29). */
public class AvailabilitySteps {

    private final MockMvc mvc;
    private final JdbcTemplate jdbc;
    private final ScenarioState state;

    public AvailabilitySteps(MockMvc mvc, JdbcTemplate jdbc, ScenarioState state) {
        this.mvc = mvc;
        this.jdbc = jdbc;
        this.state = state;
    }

    @Given("hub {string} has scooters with {int}% and {int}% battery and one in maintenance")
    public void hubHasScooters(String hubName, int firstBattery, int secondBattery) {
        long hubId = hubIdByName(hubName);
        addScooter("SC-001", hubId, "AVAILABLE", firstBattery);
        addScooter("SC-002", hubId, "AVAILABLE", secondBattery);
        addScooter("SC-003", hubId, "MAINTENANCE", 100);
    }

    @When("I check availability at {word}")
    public void iCheckAvailabilityAt(String hubName) throws Exception {
        state.lastResponse = mvc.perform(get("/api/hubs/{id}/vehicles", hubIdByName(hubName))).andReturn();
    }

    @Then("I only see the scooter with {int}%")
    public void iOnlySeeTheScooterWith(int battery) throws Exception {
        assertThat(state.lastResponse.getResponse().getStatus()).isEqualTo(HttpStatus.OK.value());
        String body = state.lastResponse.getResponse().getContentAsString(StandardCharsets.UTF_8);
        List<Integer> batteries = JsonPath.read(body, "$[*].batteryLevel");
        assertThat(batteries).containsExactly(battery);
    }

    private void addScooter(String code, long hubId, String status, int battery) {
        jdbc.update("INSERT INTO vehicle (code, hub_id, status, battery_level) VALUES (?, ?, ?, ?)",
                code, hubId, status, battery);
    }

    private long hubIdByName(String hubName) {
        return jdbc.queryForObject("SELECT id FROM hub WHERE name = ?", Long.class, hubName);
    }
}
