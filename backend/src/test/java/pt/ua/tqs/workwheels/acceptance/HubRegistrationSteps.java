package pt.ua.tqs.workwheels.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.jayway.jsonpath.JsonPath;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Steps for registering and editing hubs (SCRUM-26), driven through the REST API. */
public class HubRegistrationSteps {

    private final MockMvc mvc;
    private final ScenarioState state;
    private final TestAccounts accounts;

    public HubRegistrationSteps(MockMvc mvc, ScenarioState state, TestAccounts accounts) {
        this.mvc = mvc;
        this.state = state;
        this.accounts = accounts;
    }

    @When("I register a hub with code {string}, name {string} and capacity {int}")
    public void iRegisterAHub(String code, String name, int capacity) throws Exception {
        String body = "{\"code\":\"%s\",\"name\":\"%s\",\"capacity\":%d}".formatted(code, name, capacity);
        state.lastResponse = mvc.perform(post("/api/hubs").header("Authorization", accounts.authorization(state))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn();
    }

    @When("I change the capacity of hub {string} to {int}")
    public void iChangeTheCapacityOfHub(String code, int capacity) throws Exception {
        Map<String, Object> hub = hubWithCode(code);
        String body = "{\"name\":\"%s\",\"capacity\":%d}".formatted(hub.get("name"), capacity);
        state.lastResponse = mvc.perform(put("/api/hubs/" + hub.get("id"))
                        .header("Authorization", accounts.authorization(state))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn();
    }

    @Then("the hub request is answered with status {int}")
    public void theHubRequestIsAnsweredWithStatus(int status) {
        assertThat(state.lastResponse.getResponse().getStatus()).isEqualTo(status);
    }

    @Then("the list of hubs has {string} with capacity {int}")
    public void theListOfHubsHas(String code, int capacity) throws Exception {
        assertThat(hubWithCode(code)).containsEntry("capacity", capacity);
    }

    private Map<String, Object> hubWithCode(String code) throws Exception {
        String json = mvc.perform(get("/api/hubs")).andReturn().getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        List<Map<String, Object>> hubs = JsonPath.read(json, "$[?(@.code == '" + code + "')]");
        assertThat(hubs).as("hub %s", code).hasSize(1);
        return hubs.getFirst();
    }
}
