package pt.ua.tqs.workwheels.acceptance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.jayway.jsonpath.JsonPath;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import pt.ua.tqs.workwheels.MutableClock;
import pt.ua.tqs.workwheels.auth.Role;
import pt.ua.tqs.workwheels.telemetry.FaultEvent;
import pt.ua.tqs.workwheels.telemetry.TelemetryPort;

/**
 * Steps for the operator's maintenance tickets (SCRUM-36: list, open by hand, assign; SCRUM-37: close), driven
 * through the REST API. The caller's token and the last answer stay in this class (one instance per scenario),
 * never in ScenarioState.
 */
public class TicketSteps {

    private static final ZoneId LISBON = ZoneId.of("Europe/Lisbon");
    private static final String OPERATOR = "operator@altamar.example";
    private static final String EMPLOYEE = "employee@altamar.example";

    private final MockMvc mvc;
    private final JdbcTemplate jdbc;
    private final TestAccounts accounts;
    private final TelemetryPort telemetry;

    private String scooterCode;
    private MvcResult lastResponse;

    public TicketSteps(MockMvc mvc, JdbcTemplate jdbc, TestAccounts accounts, TelemetryPort telemetry) {
        this.mvc = mvc;
        this.jdbc = jdbc;
        this.accounts = accounts;
        this.telemetry = telemetry;
    }

    /** The scooter is AVAILABLE at Armazém A until the fault (same day and time zone as "it is H:MM"). */
    @Given("scooter {string} reported a {string} fault at {int}:{int}")
    public void scooterReportedAFaultAt(String code, String fault, int hour, int minute) {
        jdbc.update("INSERT INTO vehicle (code, hub_id, status, battery_level) "
                + "SELECT ?, id, 'AVAILABLE', 100 FROM hub WHERE code = 'WH-A'", code);
        reportFault(code, fault, hour, minute);
    }

    /** The scooter is IN_USE, out of any hub, when the fault arrives: its maintenance waits for the end of the trip. */
    @Given("scooter {string} reported a {string} fault at {int}:{int} during a trip")
    public void scooterReportedAFaultDuringATrip(String code, String fault, int hour, int minute) {
        jdbc.update("INSERT INTO vehicle (code, hub_id, status, battery_level) VALUES (?, NULL, 'IN_USE', 100)", code);
        reportFault(code, fault, hour, minute);
    }

    @Given("scooter {string} is available at hub {string}")
    public void scooterIsAvailableAtHub(String code, String hubCode) {
        jdbc.update("INSERT INTO vehicle (code, hub_id, status, battery_level) "
                + "SELECT ?, id, 'AVAILABLE', 100 FROM hub WHERE code = ?", code, hubCode);
        scooterCode = code;
    }

    /** Technicians are the OPERATOR accounts (SCRUM-36). */
    @Given("{string} is a technician")
    public void isATechnician(String email) throws Exception {
        accounts.tokenOf(email, Role.OPERATOR);
    }

    @Given("{string} is an employee")
    public void isAnEmployee(String email) throws Exception {
        accounts.tokenOf(email, Role.EMPLOYEE);
    }

    @When("I open a {string} ticket for scooter {string} because {string}")
    public void iOpenATicketByHand(String priority, String code, String reason) throws Exception {
        scooterCode = code;
        lastResponse = mvc.perform(post("/api/operator/tickets")
                .header("Authorization", bearer(OPERATOR, Role.OPERATOR))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"vehicleCode\": \"%s\", \"reason\": \"%s\", \"priority\": \"%s\"}"
                        .formatted(code, reason, priority))).andReturn();
    }

    @When("I assign its ticket to {string}")
    public void iAssignItsTicketTo(String email) throws Exception {
        lastResponse = mvc.perform(put("/api/operator/tickets/" + ticketId() + "/assignee")
                .header("Authorization", bearer(OPERATOR, Role.OPERATOR))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"technicianEmail\": \"" + email + "\"}")).andReturn();
    }

    @Then("scooter {string} is in MAINTENANCE with a ticket due {int} hours after it was opened")
    public void isInMaintenanceWithATicketDueAfter(String code, int hours) {
        assertThat(lastResponse.getResponse().getStatus()).isEqualTo(201);
        assertThat(jdbc.queryForObject("SELECT status FROM vehicle WHERE code = ?", String.class, code))
                .isEqualTo("MAINTENANCE");
        assertThat(jdbc.queryForObject("SELECT EXTRACT(EPOCH FROM m.due_at - m.opened_at) / 3600 "
                + "FROM maintenance_ticket m JOIN vehicle v ON v.id = m.vehicle_id "
                + "WHERE v.code = ? AND m.status = 'OPEN'", Long.class, code)).isEqualTo((long) hours);
    }

    @Then("{string} sees the ticket of {string} among his tickets")
    public void seesTheTicketAmongHisTickets(String email, String code) throws Exception {
        assertThat(lastResponse.getResponse().getStatus()).isEqualTo(200);
        MvcResult mine = mvc.perform(get("/api/operator/tickets").param("mine", "true")
                .header("Authorization", bearer(email, Role.OPERATOR))).andReturn();
        assertThat(this.<List<String>>read(mine, "$[*].vehicleCode")).containsExactly(code);
    }

    @Given("its ticket was closed with the intervention {string}")
    public void itsTicketWasClosed(String intervention) throws Exception {
        iCloseItsTicket(intervention);
        assertThat(lastResponse.getResponse().getStatus()).isEqualTo(200);
    }

    @When("I list the open maintenance tickets")
    public void iListTheOpenMaintenanceTickets() throws Exception {
        lastResponse = listOpenTickets(OPERATOR, Role.OPERATOR);
    }

    @When("an employee lists the open maintenance tickets")
    public void anEmployeeListsTheOpenMaintenanceTickets() throws Exception {
        lastResponse = listOpenTickets(EMPLOYEE, Role.EMPLOYEE);
    }

    @When("I close its ticket with the intervention {string}")
    public void iCloseItsTicket(String intervention) throws Exception {
        lastResponse = closeItsTicket(intervention, OPERATOR, Role.OPERATOR);
    }

    @When("an employee tries to close its ticket with the intervention {string}")
    public void anEmployeeTriesToCloseItsTicket(String intervention) throws Exception {
        lastResponse = closeItsTicket(intervention, EMPLOYEE, Role.EMPLOYEE);
    }

    @Then("I see the tickets of {string} and {string} in that order")
    public void iSeeTheTicketsInThatOrder(String first, String second) throws Exception {
        assertThat(this.<List<String>>read(lastResponse, "$[*].vehicleCode")).containsExactly(first, second);
    }

    @Then("only the ticket of {string} is overdue")
    public void onlyTheTicketOfIsOverdue(String code) throws Exception {
        assertThat(this.<List<String>>read(lastResponse, "$[?(@.overdue == true)].vehicleCode"))
                .containsExactly(code);
    }

    @Then("the ticket of {string} is not overdue")
    public void theTicketOfIsNotOverdue(String code) throws Exception {
        assertThat(this.<List<Boolean>>read(lastResponse, "$[?(@.vehicleCode == '" + code + "')].overdue"))
                .containsExactly(false);
    }

    @Then("the ticket is closed with the intervention {string}")
    public void theTicketIsClosedWithTheIntervention(String intervention) {
        assertThat(jdbc.queryForObject("SELECT status || ' ' || intervention FROM maintenance_ticket WHERE id = ?",
                String.class, ticketId())).isEqualTo("CLOSED " + intervention);
    }

    @Then("a repair time of {int} minutes is stored")
    public void aRepairTimeIsStored(int minutes) {
        assertThat(jdbc.queryForObject("SELECT EXTRACT(EPOCH FROM closed_at - opened_at) / 60 "
                + "FROM maintenance_ticket WHERE id = ?", Long.class, ticketId())).isEqualTo((long) minutes);
    }

    @Then("the scooter is AVAILABLE again at hub {string}")
    public void theScooterIsAvailableAgainAtHub(String hubCode) {
        assertThat(jdbc.queryForObject("SELECT v.status || ' ' || h.code FROM vehicle v JOIN hub h ON h.id = v.hub_id "
                + "WHERE v.code = ?", String.class, scooterCode)).isEqualTo("AVAILABLE " + hubCode);
    }

    @Then("the ticket is no longer in the list of open tickets")
    public void theTicketIsNoLongerInTheList() throws Exception {
        assertThat(this.<List<String>>read(listOpenTickets(OPERATOR, Role.OPERATOR), "$[*].vehicleCode"))
                .doesNotContain(scooterCode);
    }

    @Then("the ticket request is refused with status {int}")
    public void theTicketRequestIsRefusedWithStatus(int status) {
        assertThat(lastResponse.getResponse().getStatus()).isEqualTo(status);
    }

    @Then("the ticket request is refused with status {int} and the reason {string}")
    public void theTicketRequestIsRefusedWithTheReason(int status, String reason) throws Exception {
        theTicketRequestIsRefusedWithStatus(status);
        assertThat(this.<String>read(lastResponse, "$.detail")).isEqualTo(reason);
    }

    @Then("the scooter is still in MAINTENANCE")
    public void theScooterIsStillInMaintenance() {
        assertThat(jdbc.queryForObject("SELECT status FROM vehicle WHERE code = ?", String.class, scooterCode))
                .isEqualTo("MAINTENANCE");
    }

    @Then("the ticket is still open")
    public void theTicketIsStillOpen() {
        assertThat(jdbc.queryForObject("SELECT status FROM maintenance_ticket WHERE id = ?", String.class,
                ticketId())).isEqualTo("OPEN");
    }

    private void reportFault(String code, String fault, int hour, int minute) {
        scooterCode = code;
        Instant at = ZonedDateTime.ofInstant(MutableClock.DEFAULT_NOW, LISBON)
                .with(LocalTime.of(hour, minute)).toInstant();
        telemetry.receiveFault(new FaultEvent(code, at, "FAULT", fault));
    }

    private MvcResult listOpenTickets(String email, Role role) throws Exception {
        return mvc.perform(get("/api/operator/tickets").header("Authorization", bearer(email, role))).andReturn();
    }

    private MvcResult closeItsTicket(String intervention, String email, Role role) throws Exception {
        return mvc.perform(post("/api/operator/tickets/" + ticketId() + "/close")
                .header("Authorization", bearer(email, role))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"intervention\": \"" + intervention + "\"}")).andReturn();
    }

    private String bearer(String email, Role role) throws Exception {
        return "Bearer " + accounts.tokenOf(email, role);
    }

    /** The latest ticket of the scenario's scooter. */
    private long ticketId() {
        return jdbc.queryForObject("SELECT m.id FROM maintenance_ticket m JOIN vehicle v ON v.id = m.vehicle_id "
                + "WHERE v.code = ? ORDER BY m.id DESC LIMIT 1", Long.class, scooterCode);
    }

    private <T> T read(MvcResult result, String path) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(StandardCharsets.UTF_8), path);
    }
}
