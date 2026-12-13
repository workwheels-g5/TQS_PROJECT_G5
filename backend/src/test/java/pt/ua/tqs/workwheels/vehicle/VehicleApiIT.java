package pt.ua.tqs.workwheels.vehicle;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pt.ua.tqs.workwheels.AccessTestSupport.operator;
import pt.ua.tqs.workwheels.TestcontainersConfiguration;

/** Full stack: HTTP -> service -> JPA -> Flyway-migrated PostgreSQL (Testcontainers). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class VehicleApiIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    private long gateHubId;

    @BeforeEach
    void cleanFleet() {
        jdbc.execute("DELETE FROM trip");
        jdbc.execute("DELETE FROM maintenance_ticket");
        jdbc.execute("DELETE FROM reservation");
        jdbc.execute("DELETE FROM vehicle");
        gateHubId = jdbc.queryForObject(
            "SELECT id FROM hub WHERE code = 'GATE'", Long.class);
    }

    @Test
    void registeredScooterIsStoredAsAvailableAtTheHub() throws Exception {
        register("SC-001", gateHubId)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.hubCode").value("GATE"))
                .andExpect(jsonPath("$.status").value("AVAILABLE"));
    }

    @Test
    void sameCodeCannotBeRegisteredTwice() throws Exception {
        register("SC-001", gateHubId).andExpect(status().isCreated());

        register("SC-001", gateHubId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("scooter code already registered"));
    }

    @Test
    void scooterCannotBeRegisteredAtAnUnknownHub() throws Exception {
        register("SC-001", -1L).andExpect(status().isNotFound());
    }

    private ResultActions register(String code, long hubId) throws Exception {
        return mvc.perform(post("/api/vehicles").with(operator())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\": \"%s\", \"hubId\": %d}".formatted(code, hubId)));
    }
}
