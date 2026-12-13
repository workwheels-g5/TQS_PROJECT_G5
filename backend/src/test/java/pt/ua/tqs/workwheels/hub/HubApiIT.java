package pt.ua.tqs.workwheels.hub;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pt.ua.tqs.workwheels.AccessTestSupport.operator;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import pt.ua.tqs.workwheels.TestcontainersConfiguration;

/**
 * Full stack: HTTP -> service -> JPA -> Flyway-migrated PostgreSQL (Testcontainers).
 * Each test runs in a transaction that is rolled back, so the seeded hubs stay as they are.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class HubApiIT {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void returnsTheFiveSeededHubsSortedByName() throws Exception {
        mvc.perform(get("/api/hubs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[0].name").value("Armazém A"));
    }

    @Test
    void registeredHubCanBeReadBack() throws Exception {
        String location = mvc.perform(post("/api/hubs").with(operator()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"LAB\",\"name\":\"Laboratório\",\"capacity\":6}"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(get(location))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("LAB"))
                .andExpect(jsonPath("$.capacity").value(6));
    }

    @Test
    void codeOfASeededHubCannotBeReused() throws Exception {
        mvc.perform(post("/api/hubs").with(operator()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"GATE\",\"name\":\"Portaria 2\",\"capacity\":4}"))
                .andExpect(status().isConflict());
    }

    @Test
    void capacityCannotGoBelowTheScootersDockedThere() throws Exception {
        Long hubId = jdbc.queryForObject("SELECT id FROM hub WHERE code = 'WH-A'", Long.class);
        for (int i = 1; i <= 3; i++) {
            jdbc.update("INSERT INTO vehicle (code, hub_id, status, battery_level) VALUES (?, ?, 'AVAILABLE', 90)",
                    "SC-IT-" + i, hubId);
        }

        mvc.perform(put("/api/hubs/" + hubId).with(operator()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Armazém A\",\"capacity\":2}"))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/hubs/" + hubId).with(operator()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Armazém A\",\"capacity\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.capacity").value(3));
    }

    @Test
    void unknownHubIs404() throws Exception {
        mvc.perform(get("/api/hubs/999999")).andExpect(status().isNotFound());
    }
}
