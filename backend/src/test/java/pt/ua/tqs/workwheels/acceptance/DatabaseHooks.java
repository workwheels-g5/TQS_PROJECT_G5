package pt.ua.tqs.workwheels.acceptance;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;

import io.cucumber.java.Before;


public class DatabaseHooks {
    private static final List<Object[]> SEEDED_HUBS = List.of(
            new Object[] {"Portaria", 10, "GATE"},
            new Object[] {"Edifício Administrativo", 12, "ADMIN"},
            new Object[] {"Produção", 15, "PROD"},
            new Object[] {"Armazém A", 8, "WH-A"},
            new Object[] {"Armazém B", 8, "WH-B"});

    private final JdbcTemplate jdbc;

    public DatabaseHooks(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Before(order = 10)
    public void emptyTheFleet() {

        jdbc.execute("DELETE FROM reservation");
        jdbc.execute("DELETE FROM trip");
        jdbc.execute("DELETE FROM maintenance_ticket");
        jdbc.execute("DELETE FROM vehicle");
    }

    @Before(order = 20)
    public void emptyEmployees() {
        jdbc.execute("DELETE FROM employee");
        jdbc.update("DELETE FROM department_quota WHERE department <> 'Logística'");
    }

    @Before(order = 100)
    public void resetHubsToTheSeed() {
        jdbc.update("DELETE FROM hub WHERE code NOT IN ('GATE', 'ADMIN', 'PROD', 'WH-A', 'WH-B')");
        jdbc.batchUpdate("UPDATE hub SET name = ?, capacity = ? WHERE code = ?", SEEDED_HUBS);
    }
}
