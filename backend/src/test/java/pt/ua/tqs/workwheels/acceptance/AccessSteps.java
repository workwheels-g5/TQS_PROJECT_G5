package pt.ua.tqs.workwheels.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import pt.ua.tqs.workwheels.auth.Role;

/** Steps for roles (SCRUM-25), driven through the REST API. */
public class AccessSteps {

    private final MockMvc mvc;
    private final JdbcTemplate jdbc;
    private final ScenarioState state;
    private final TestAccounts accounts;

    public AccessSteps(MockMvc mvc, JdbcTemplate jdbc, ScenarioState state, TestAccounts accounts) {
        this.mvc = mvc;
        this.jdbc = jdbc;
        this.state = state;
        this.accounts = accounts;
    }

    @Given("I am logged in as an employee")
    public void iAmLoggedInAsAnEmployee() throws Exception {
        loggedInAs("employee@altamar.example", Role.EMPLOYEE);
    }

    @Given("I am logged in as an operator")
    public void iAmLoggedInAsAnOperator() throws Exception {
        loggedInAs("operator@altamar.example", Role.OPERATOR);
    }

    @Given("I am logged in as an admin")
    public void iAmLoggedInAsAnAdmin() throws Exception {
        loggedInAs("admin@altamar.example", Role.ADMIN);
    }

    @When("{string} logs in with password {string}")
    public void logsInWithPassword(String email, String password) throws Exception {
        state.token = accounts.login(email, password);
    }

    @When("I change the role of {string} to {string}")
    public void iChangeTheRoleOf(String email, String role) throws Exception {
        Long id = jdbc.queryForObject("SELECT id FROM employee WHERE email = ?", Long.class, email);
        state.lastResponse = mvc.perform(patch("/api/admin/employees/" + id + "/role")
                        .header("Authorization", accounts.authorization(state))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"%s\"}".formatted(role)))
                .andReturn();
    }

    @Then("the role change is answered with status {int}")
    public void theRoleChangeIsAnsweredWithStatus(int status) {
        assertThat(state.lastResponse.getResponse().getStatus()).isEqualTo(status);
    }

    private void loggedInAs(String email, Role role) throws Exception {
        state.token = accounts.tokenOf(email, role);
    }
}
