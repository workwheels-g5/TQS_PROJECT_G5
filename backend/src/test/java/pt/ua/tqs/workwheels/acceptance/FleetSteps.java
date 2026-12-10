package pt.ua.tqs.workwheels.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.jayway.jsonpath.JsonPath;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** Steps for hubs and scooters, driven through the REST API. */
public class FleetSteps {

    private final MockMvc mvc;
    private final JdbcTemplate jdbc;
    private final ScenarioState state;
    private final TestAccounts accounts;

    public FleetSteps(MockMvc mvc, JdbcTemplate jdbc, ScenarioState state, TestAccounts accounts) {
        this.mvc = mvc;
        this.jdbc = jdbc;
        this.state = state;
        this.accounts = accounts;
    }

    @Given("hub {string} with capacity {int} and {int} scooters")
    public void hubWithCapacityAndScooters(String hubName, int capacity, int scooters) {
        state.hubId = hubIdByName(hubName);
        jdbc.update("UPDATE hub SET capacity = ? WHERE id = ?", capacity, state.hubId);
        for (int i = 1; i <= scooters; i++) {
            jdbc.update("INSERT INTO vehicle (code, hub_id, status, battery_level) VALUES (?, ?, 'AVAILABLE', 100)",
                    "SC-9%02d".formatted(i), state.hubId);
        }
    }

    @When("I register scooter {string} at that hub")
    public void iRegisterScooterAtThatHub(String code) throws Exception {
        register(code);
    }

    @When("I try to register another scooter there")
    public void iTryToRegisterAnotherScooterThere() throws Exception {
        register("SC-100");
    }

    @Then("the scooter is AVAILABLE at the hub")
    public void theScooterIsAvailableAtTheHub() throws Exception {
        assertThat(state.lastResponse.getResponse().getStatus()).isEqualTo(HttpStatus.CREATED.value());
        String body = body(state.lastResponse);
        String hubCode = jdbc.queryForObject("SELECT code FROM hub WHERE id = ?", String.class, state.hubId);
        assertThat(JsonPath.<String>read(body, "$.status")).isEqualTo("AVAILABLE");
        assertThat(JsonPath.<String>read(body, "$.hubCode")).isEqualTo(hubCode);
    }

    @Then("it is rejected with reason {string}")
    public void itIsRejectedWithReason(String reason) {
        assertThat(state.rejectionReason).isEqualTo(reason);
    }

    private void register(String code) throws Exception {
        state.lastResponse = mvc.perform(post("/api/vehicles")
                        .header("Authorization", accounts.authorization(state))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\": \"%s\", \"hubId\": %d}".formatted(code, state.hubId)))
                .andReturn();
        if (state.lastResponse.getResponse().getStatus() == HttpStatus.CONFLICT.value()) {
            state.rejectionReason = JsonPath.read(body(state.lastResponse), "$.detail");
        }
    }

    private Long hubIdByName(String hubName) {
        return jdbc.queryForObject("SELECT id FROM hub WHERE name = ?", Long.class, hubName);
    }

    private static String body(MvcResult result) throws Exception {
        return result.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
