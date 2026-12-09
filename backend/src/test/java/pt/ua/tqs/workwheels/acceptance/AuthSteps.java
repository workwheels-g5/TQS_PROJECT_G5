package pt.ua.tqs.workwheels.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.jayway.jsonpath.JsonPath;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.nio.charset.StandardCharsets;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/** Steps for employee registration and login (SCRUM-24), driven through the REST API. */
public class AuthSteps {

    private final MockMvc mvc;
    private final JdbcTemplate jdbc;
    private final ScenarioState state;

    public AuthSteps(MockMvc mvc, JdbcTemplate jdbc, ScenarioState state) {
        this.mvc = mvc;
        this.jdbc = jdbc;
        this.state = state;
    }

    @Given("an employee registered with email {string} and password {string}")
    public void anEmployeeRegisteredWith(String email, String password) throws Exception {
        register("Ana Silva", email, password, "HR");
        assertThat(state.lastResponse.getResponse().getStatus()).isEqualTo(201);
    }

    @When("I register as {string} with email {string}, password {string} and department {string}")
    public void iRegisterAs(String name, String email, String password, String department) throws Exception {
        register(name, email, password, department);
    }

    @When("I log in with email {string} and password {string}")
    public void iLogInWith(String email, String password) throws Exception {
        String body = "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password);
        state.lastResponse = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(body)).andReturn();
    }

    @Then("the authentication request is answered with status {int}")
    public void theRequestIsAnsweredWithStatus(int status) {
        assertThat(state.lastResponse.getResponse().getStatus()).isEqualTo(status);
    }

    @Then("the account shows name {string}, email {string} and department {string}")
    public void theAccountShows(String name, String email, String department) throws Exception {
        String json = body();
        assertThat((String) JsonPath.read(json, "$.name")).isEqualTo(name);
        assertThat((String) JsonPath.read(json, "$.email")).isEqualTo(email);
        assertThat((String) JsonPath.read(json, "$.department")).isEqualTo(department);
    }

    @Then("the account has the role {string}")
    public void theAccountHasTheRole(String role) throws Exception {
        assertThat((String) JsonPath.read(body(), "$.role")).isEqualTo(role);
    }

    @Then("the message says {string}")
    public void theMessageSays(String message) throws Exception {
        assertThat((String) JsonPath.read(body(), "$.detail")).contains(message);
    }

    @Then("I receive a session token")
    public void iReceiveASessionToken() throws Exception {
        assertThat((String) JsonPath.read(body(), "$.token")).isNotBlank();
    }

    @Then("I receive no session token")
    public void iReceiveNoSessionToken() throws Exception {
        assertThat(body()).doesNotContain("\"token\"");
    }

    @Then("the stored password for {string} is not {string}")
    public void theStoredPasswordIsNot(String email, String password) {
        String stored = jdbc.queryForObject("SELECT password_hash FROM employee WHERE email = ?", String.class, email);
        assertThat(stored).isNotEqualTo(password).doesNotContain(password);
    }

    private void register(String name, String email, String password, String department) throws Exception {
        String json = "{\"name\":\"%s\",\"email\":\"%s\",\"password\":\"%s\",\"department\":\"%s\"}"
                .formatted(name, email, password, department);
        state.lastResponse = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(json)).andReturn();
    }

    private String body() throws Exception {
        return state.lastResponse.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
