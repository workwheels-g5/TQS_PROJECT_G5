package pt.ua.tqs.workwheels.acceptance;

import io.cucumber.java.Before;
import org.springframework.jdbc.core.JdbcTemplate;

/** Every scenario starts with an empty fleet; hubs keep their seed data. */
public class DatabaseHooks {

    private final JdbcTemplate jdbc;

    public DatabaseHooks(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Before
    public void emptyTheFleet() {
        jdbc.execute("DELETE FROM vehicle");
    }
}
