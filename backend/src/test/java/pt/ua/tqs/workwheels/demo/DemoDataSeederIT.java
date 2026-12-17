package pt.ua.tqs.workwheels.demo;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import pt.ua.tqs.workwheels.TestcontainersConfiguration;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class DemoDataSeederIT {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PasswordEncoder encoder;

    @Autowired
    private ApplicationContext context;

    @Test
    void demoSeederIsDisabledByDefault() {
        assertTrue(context.getBeansOfType(DemoDataSeeder.class).isEmpty());
    }

    @Test
    void createsRepresentativeDataWithoutDuplicates() throws Exception {
        jdbc.execute("DELETE FROM trip");
        jdbc.execute("DELETE FROM maintenance_ticket");
        jdbc.execute("DELETE FROM reservation");
        jdbc.execute("DELETE FROM vehicle");
        jdbc.execute("DELETE FROM employee WHERE email LIKE 'demo.%@altamar.example'");
        jdbc.execute("DELETE FROM department_quota");

        String employeePassword = UUID.randomUUID().toString();

        MockEnvironment env = new MockEnvironment()
                .withProperty("DEMO_EMPLOYEE_PASSWORD", employeePassword)
                .withProperty("DEMO_OPERATOR_PASSWORD", UUID.randomUUID().toString())
                .withProperty("DEMO_MANAGER_PASSWORD", UUID.randomUUID().toString())
                .withProperty("DEMO_ADMIN_PASSWORD", UUID.randomUUID().toString());

        DemoDataSeeder seeder = new DemoDataSeeder(jdbc, encoder, env);

        seeder.run(null);
        assertDemoData();

        String hash = jdbc.queryForObject("""
                SELECT password_hash FROM employee
                WHERE email = 'demo.logistica@altamar.example'
                """, String.class);

        assertTrue(encoder.matches(employeePassword, hash));
        assertNotEquals(employeePassword, hash);

        jdbc.update("""
                UPDATE department_quota
                SET max_scooters = 7
                WHERE department = 'Logística'
                """);

        seeder.run(null);
        assertDemoData();

        assertEquals(7, count("""
                SELECT max_scooters FROM department_quota
                WHERE department = 'Logística'
                """));

        assertEquals(hash, jdbc.queryForObject("""
                SELECT password_hash FROM employee
                WHERE email = 'demo.logistica@altamar.example'
                """, String.class));
    }

    private void assertDemoData() {
        assertEquals(5, count("""
                SELECT COUNT(*) FROM hub
                WHERE code IN ('GATE', 'ADMIN', 'PROD', 'WH-A', 'WH-B')
                """));

        assertEquals(40, count("SELECT COUNT(*) FROM vehicle"));

        assertEquals(38, count("""
                SELECT COUNT(*) FROM vehicle
                WHERE status = 'AVAILABLE'
                """));

        assertEquals(2, count("""
                SELECT COUNT(*) FROM vehicle
                WHERE status = 'MAINTENANCE'
                """));

        assertEquals(6, count("""
                SELECT COUNT(*) FROM employee
                WHERE email LIKE 'demo.%@altamar.example'
                """));

        assertEquals(4, count("""
                SELECT COUNT(DISTINCT role) FROM employee
                WHERE email LIKE 'demo.%@altamar.example'
                """));

        assertEquals(4, count("SELECT COUNT(*) FROM department_quota"));

        assertEquals(6, count("""
                SELECT COUNT(*) FROM trip
                WHERE status = 'COMPLETED'
                """));

        assertEquals(4, count("SELECT COUNT(*) FROM maintenance_ticket"));

        assertEquals(2, count("""
                SELECT COUNT(*) FROM maintenance_ticket
                WHERE status = 'OPEN'
                """));

        assertEquals(2, count("""
                SELECT COUNT(*) FROM maintenance_ticket
                WHERE status = 'CLOSED'
                AND closed_at IS NOT NULL
                AND intervention IS NOT NULL
                """));

        assertEquals(0, count("""
                SELECT COUNT(*) FROM hub h
                WHERE h.capacity < (
                    SELECT COUNT(*) FROM vehicle v
                    WHERE v.hub_id = h.id
                )
                """));
    }

    private int count(String sql) {
        return jdbc.queryForObject(sql, Integer.class);
    }
}
