package pt.ua.tqs.workwheels.acceptance;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import org.springframework.jdbc.core.JdbcTemplate;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import pt.ua.tqs.workwheels.telemetry.FaultEvent;
import pt.ua.tqs.workwheels.telemetry.TelemetryPort;
import pt.ua.tqs.workwheels.telemetry.TelemetryReading;

public class MaintenanceSteps {

    private final JdbcTemplate jdbc;
    private final TelemetryPort telemetry;

    private String scooterCode;
    private Instant eventTime;

    public MaintenanceSteps(
            JdbcTemplate jdbc,
            TelemetryPort telemetry) {
        this.jdbc = jdbc;
        this.telemetry = telemetry;
    }

    @Given("scooter {string} is available")
    public void scooterIsAvailable(String code) {
        scooterCode = code;
        eventTime = Instant.parse("2026-12-01T09:00:00Z");

        jdbc.update("""
                INSERT INTO vehicle
                    (code, hub_id, status, battery_level)
                SELECT ?, id, 'AVAILABLE', 100
                FROM hub WHERE code = 'WH-A'
                """, code);
    }

    @When("its battery level drops to {int} percent")
    public void batteryLevelDrops(int batteryLevel) {
        eventTime = eventTime.plusSeconds(60);

        telemetry.receive(new TelemetryReading(
                scooterCode,
                eventTime,
                batteryLevel,
                "WH-A",
                null,
                true,
                0.0));
    }

    @When("the scooter reports a {string} fault")
    public void scooterReportsFault(String code) {
        eventTime = eventTime.plusSeconds(60);

        telemetry.receiveFault(new FaultEvent(
                scooterCode,
                eventTime,
                "FAULT",
                code));
    }

    @Then("the scooter is in MAINTENANCE")
    public void scooterIsInMaintenance() {
        String status = jdbc.queryForObject(
                "SELECT status FROM vehicle WHERE code = ?",
                String.class,
                scooterCode);

        assertThat(status).isEqualTo("MAINTENANCE");
    }

    @Then("an open maintenance ticket exists for the scooter")
    public void openMaintenanceTicketExists() {
        assertThat(countOpenTickets()).isEqualTo(1);
    }

    @Then("the maintenance ticket has a deadline of {int} hours")
    public void maintenanceTicketHasDeadline(int hours) {
        Long slaHours = jdbc.queryForObject("""
                SELECT EXTRACT(EPOCH FROM
                    (m.due_at - m.opened_at)) / 3600
                FROM maintenance_ticket m
                JOIN vehicle v ON v.id = m.vehicle_id
                WHERE v.code = ? AND m.status = 'OPEN'
                """, Long.class, scooterCode);

        assertThat(slaHours).isEqualTo((long) hours);
    }

    @Then("the scooter has exactly {int} open maintenance ticket")
    public void scooterHasExactlyOpenTickets(int expected) {
        assertThat(countOpenTickets()).isEqualTo(expected);
    }

    private int countOpenTickets() {
        Integer count = jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM maintenance_ticket m
                JOIN vehicle v ON v.id = m.vehicle_id
                WHERE v.code = ? AND m.status = 'OPEN'
                """, Integer.class, scooterCode);

        return count;
    }
}
