package pt.ua.tqs.workwheels.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.jayway.jsonpath.JsonPath;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;

/** Steps for reading hubs, driven through the REST API. */
public class HubSteps {

    private final MockMvc mvc;
    private final ScenarioState state;

    public HubSteps(MockMvc mvc, ScenarioState state) {
        this.mvc = mvc;
        this.state = state;
    }

    @When("I ask for the list of hubs")
    public void iAskForTheListOfHubs() throws Exception {
        state.lastResponse = mvc.perform(get("/api/hubs")).andReturn();
    }

    @Then("I see {int} hubs")
    public void iSeeHubs(int count) throws Exception {
        assertThat(state.lastResponse.getResponse().getStatus()).isEqualTo(HttpStatus.OK.value());
        assertThat(hubs()).hasSize(count);
    }

    @Then("the first hub is {string} with capacity {int}")
    public void theFirstHubIsWithCapacity(String name, int capacity) throws Exception {
        Map<String, Object> first = hubs().getFirst();
        assertThat(first).containsEntry("name", name).containsEntry("capacity", capacity);
    }

    private List<Map<String, Object>> hubs() throws Exception {
        return JsonPath.read(state.lastResponse.getResponse().getContentAsString(StandardCharsets.UTF_8), "$");
    }
}
