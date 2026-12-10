package pt.ua.tqs.workwheels.acceptance;

import io.cucumber.java.Before;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Every scenario starts from the seeded campus with an empty fleet: scenarios share the Spring context and the
 * PostgreSQL container with the *IT tests, so data left by one test must not change the result of another
 * (QA Manual 5.1). Hooks for tables that reference hubs must run before the hub reset (lower {@code order}).
 */
public class DatabaseHooks {

    /** Same rows as V1__create_hub.sql: code, name, capacity. */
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
        jdbc.execute("DELETE FROM trip");
        jdbc.execute("DELETE FROM vehicle");
    }

    @Before(order = 20)
    public void emptyEmployees() {
        jdbc.execute("DELETE FROM employee");
    }

    @Before(order = 100)
    public void resetHubsToTheSeed() {
        jdbc.update("DELETE FROM hub WHERE code NOT IN ('GATE', 'ADMIN', 'PROD', 'WH-A', 'WH-B')");
        jdbc.batchUpdate("UPDATE hub SET name = ?, capacity = ? WHERE code = ?", SEEDED_HUBS);
    }
}
