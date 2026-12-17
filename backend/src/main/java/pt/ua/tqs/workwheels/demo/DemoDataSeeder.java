package pt.ua.tqs.workwheels.demo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Map;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("demo")
public class DemoDataSeeder implements ApplicationRunner {

    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;
    private final Environment environment;

    public DemoDataSeeder(JdbcTemplate jdbc, PasswordEncoder encoder,
                          Environment environment) {
        this.jdbc = jdbc;
        this.encoder = encoder;
        this.environment = environment;
    }

    @Override
    @Transactional(rollbackFor = IOException.class)
    public void run(ApplicationArguments args) throws IOException {
        Map<String, String> passwords = Map.of(
                "EMPLOYEE", readPassword("DEMO_EMPLOYEE_PASSWORD"),
                "OPERATOR", readPassword("DEMO_OPERATOR_PASSWORD"),
                "CLIENT_MANAGER", readPassword("DEMO_MANAGER_PASSWORD"),
                "ADMIN", readPassword("DEMO_ADMIN_PASSWORD")
        );

        if (new HashSet<>(passwords.values()).size() != passwords.size()) {
            throw new IllegalStateException(
                    "Demo passwords must be different for each role");
        }

        executeSql("fleet.sql");
        executeSql("quotas.sql");

        seedEmployee("Demo Logistics Employee", "demo.logistica",
                "Logística", "EMPLOYEE", passwords);
        seedEmployee("Demo Production Employee", "demo.producao",
                "Produção", "EMPLOYEE", passwords);
        seedEmployee("Demo Administration Employee", "demo.administracao",
                "Administração", "EMPLOYEE", passwords);
        seedEmployee("Demo Operator", "demo.operator",
                "Manutenção", "OPERATOR", passwords);
        seedEmployee("Demo Client Manager", "demo.manager",
                "Administração", "CLIENT_MANAGER", passwords);
        seedEmployee("Demo Administrator", "demo.admin",
                "Administração", "ADMIN", passwords);

        executeSql("trips.sql");
        executeSql("maintenance.sql");
    }

    private String readPassword(String variable) {
        String password = environment.getRequiredProperty(variable);

        if (password.isBlank() || password.length() < 12
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException(
                    variable + " must have at least 12 characters"
                            + " and at most 72 UTF-8 bytes");
        }

        return password;
    }

    private void seedEmployee(String name, String username,
                              String department, String role,
                              Map<String, String> passwords) {
        jdbc.update("""
                INSERT INTO employee
                    (name, email, password_hash, department, role)
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT DO NOTHING
                """,
                name,
                username + "@altamar.example",
                encoder.encode(passwords.get(role)),
                department,
                role);
    }

    private void executeSql(String filename) throws IOException {
        ClassPathResource resource =
                new ClassPathResource("demo/" + filename);

        jdbc.execute(resource.getContentAsString(StandardCharsets.UTF_8));
    }
}
