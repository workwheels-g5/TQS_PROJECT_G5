package pt.ua.tqs.workwheels.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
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
import pt.ua.tqs.workwheels.TestcontainersConfiguration;

/** Full stack with real tokens: register, log in, be refused, get promoted by an admin, log in again, be allowed. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RoleAccessIT {

    private static final String PASSWORD = "s3cret-pass";
    private static final String ANA = "ana@altamar.example";
    private static final String ADMIN = "admin@altamar.example";
    private static final String NEW_HUB = "{\"code\":\"LAB\",\"name\":\"Laboratório\",\"capacity\":6}";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    @AfterEach
    void cleanUp() {
        jdbc.execute("DELETE FROM employee");
        jdbc.update("DELETE FROM hub WHERE code = 'LAB'");
    }

    private long register(String email) throws Exception {
        String body = "{\"name\":\"Ana Silva\",\"email\":\"%s\",\"password\":\"%s\",\"department\":\"HR\"}"
                .formatted(email, PASSWORD);
        String json = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private String login(String email) throws Exception {
        String body = "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD);
        String json = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.token");
    }

    /** Setup only: the first admin is promoted in the database, like on the VM (see the README). */
    private String loggedInAdmin() throws Exception {
        register(ADMIN);
        jdbc.update("UPDATE employee SET role = 'ADMIN' WHERE email = ?", ADMIN);
        return login(ADMIN);
    }

    private ResultActions registerHub(String token) throws Exception {
        return mvc.perform(post("/api/hubs").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(NEW_HUB));
    }

    private ResultActions changeRole(String token, long id, String role) throws Exception {
        return mvc.perform(patch("/api/admin/employees/" + id + "/role").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"%s\"}".formatted(role)));
    }

    @Test
    void theDocumentationIsPublicButReadOnly() throws Exception {
        mvc.perform(get("/api/docs")).andExpect(status().isOk());
        mvc.perform(get("/api/docs/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(post("/api/docs")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/docs/swagger-ui/index.html")).andExpect(status().isUnauthorized());
    }

    @Test
    void anEmployeeIsRefusedUntilAnAdminMakesThemAnOperator() throws Exception {
        long anaId = register(ANA);
        String employeeToken = login(ANA);
        registerHub(employeeToken).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("access denied"));

        changeRole(loggedInAdmin(), anaId, "OPERATOR")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("OPERATOR"));

        // The role is read from the token: the old one keeps the old role until it expires.
        registerHub(employeeToken).andExpect(status().isForbidden());
        registerHub(login(ANA)).andExpect(status().isCreated());
    }

    @Test
    void aRegisteredEmployeeIsStoredAndPromotedInTheDatabase() throws Exception {
        long anaId = register(ANA);

        changeRole(loggedInAdmin(), anaId, "CLIENT_MANAGER").andExpect(status().isOk());

        assertThat(jdbc.queryForObject("SELECT role FROM employee WHERE id = ?", String.class, anaId))
                .isEqualTo("CLIENT_MANAGER");
    }

    @Test
    void aTokenWithoutTheAdminRoleCannotChangeRoles() throws Exception {
        long anaId = register(ANA);

        changeRole(login(ANA), anaId, "ADMIN").andExpect(status().isForbidden());
        mvc.perform(patch("/api/admin/employees/" + anaId + "/role").contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"ADMIN\"}")).andExpect(status().isUnauthorized());

        assertThat(jdbc.queryForObject("SELECT role FROM employee WHERE id = ?", String.class, anaId))
                .isEqualTo("EMPLOYEE");
    }

    @Test
    void anAdminCannotChangeTheirOwnRole() throws Exception {
        String adminToken = loggedInAdmin();
        long adminId = jdbc.queryForObject("SELECT id FROM employee WHERE email = ?", Long.class, ADMIN);

        changeRole(adminToken, adminId, "EMPLOYEE")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("an admin cannot change their own role"));
    }

    @Test
    void unknownEmployeeIs404AndUnknownRoleIs422() throws Exception {
        String adminToken = loggedInAdmin();
        long anaId = register(ANA);

        changeRole(adminToken, anaId + 1000, "OPERATOR").andExpect(status().isNotFound());
        changeRole(adminToken, anaId, "SUPERUSER").andExpect(status().is(422));
    }

    @Test
    void publicEndpointsNeedNoToken() throws Exception {
        mvc.perform(get("/api/hubs")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        assertThat(mvc.perform(get("/actuator/info")).andReturn().getResponse().getStatus()).isNotIn(401, 403);
        assertThat(mvc.perform(get("/actuator/prometheus")).andReturn().getResponse().getStatus()).isNotIn(401, 403);
    }
}
