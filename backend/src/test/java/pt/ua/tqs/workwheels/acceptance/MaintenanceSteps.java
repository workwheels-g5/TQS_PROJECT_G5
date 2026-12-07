package pt.ua.tqs.workwheels.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.sql.Timestamp;
import java.time.Instant;
import org.springframework.jdbc.core.JdbcTemplate;
import pt.ua.tqs.workwheels.telemetry.FaultEvent;
import pt.ua.tqs.workwheels.telemetry.TelemetryPort;
import pt.ua.tqs.workwheels.telemetry.TelemetryReading;

/**
 * Steps for automatic maintenance tickets, driven through the {@link TelemetryPort} (the MQTT transport itself is
 * covered by MqttTelemetryIT).
 */
public class MaintenanceSteps {

    private final TelemetryPort telemetry;
    private final JdbcTemplate jdbc;

    public MaintenanceSteps(TelemetryPort telemetry, JdbcTemplate jdbc) {
        this.telemetry = telemetry;
        this.jdbc = jdbc;
    }

    @Given("scooter {string} is AVAILABLE at hub {string}")
    public void scooterIsAvailableAtHub(String code, String hubName) {
        jdbc.update("INSERT INTO vehicle (code, hub_id, status, battery_level) "
                + "SELECT ?, id, 'AVAILABLE', 100 FROM hub WHERE name = ?", code, hubName);
    }

    @When("telemetry reports battery {int} % for {string} at {string}")
    public void telemetryReportsBattery(int battery, String code, String at) {
        telemetry.receive(new TelemetryReading(code, Instant.parse(at), battery, "WH-A", null, true, 0));
    }

    /** Also used as a Given: Cucumber matches steps by text, not by keyword. */
    @When("scooter {string} reports a FAULT {string} at {string}")
    public void scooterReportsAFault(String code, String faultCode, String at) {
        telemetry.receiveFault(new FaultEvent(code, Instant.parse(at), FaultEvent.FAULT, faultCode));
    }

    @Then("scooter {string} is {word}")
    public void scooterIs(String code, String status) {
        assertThat(jdbc.queryForObject("SELECT status FROM vehicle WHERE code = ?", String.class, code))
                .isEqualTo(status);
    }

    @Then("scooter {string} has an open ticket due at {string}")
    public void scooterHasAnOpenTicketDueAt(String code, String dueAt) {
        Timestamp due = jdbc.queryForObject("SELECT t.due_at FROM maintenance_ticket t "
                + "JOIN vehicle v ON v.id = t.vehicle_id WHERE v.code = ? AND t.status = 'OPEN'", Timestamp.class, code);
        assertThat(due.toInstant()).isEqualTo(Instant.parse(dueAt));
    }

    @Then("scooter {string} has {int} open tickets")
    public void scooterHasOpenTickets(String code, int count) {
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM maintenance_ticket t "
                + "JOIN vehicle v ON v.id = t.vehicle_id WHERE v.code = ? AND t.status = 'OPEN'", Integer.class, code))
                .isEqualTo(count);
    }
}
