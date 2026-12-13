package pt.ua.tqs.workwheels.acceptance;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.test.web.servlet.MockMvc;
import pt.ua.tqs.workwheels.auth.Role;

/**
 * Accounts for the steps that are not about access control: registered through the API, promoted with SQL
 * (setup only, like the first admin on the VM) and logged in, so the steps send a real token.
 * Lazy: only the scenarios need it, the other Spring tests that scan this package have no MockMvc.
 */
@Component
@Lazy
public class TestAccounts {

    static final String PASSWORD = "s3cret-pass";
    private static final String OPERATOR_EMAIL = "operator@altamar.example";

    private final MockMvc mvc;
    private final JdbcTemplate jdbc;

    public TestAccounts(MockMvc mvc, JdbcTemplate jdbc) {
        this.mvc = mvc;
        this.jdbc = jdbc;
    }

    /** The Authorization header of the logged in user of the scenario; an operator when nobody logged in. */
    String authorization(ScenarioState state) throws Exception {
        String token = state.token != null ? state.token : tokenOf(OPERATOR_EMAIL, Role.OPERATOR);
        return "Bearer " + token;
    }

    /** Creates the account if it does not exist yet, gives it the role and logs in. */
    String tokenOf(String email, Role role) throws Exception {
        Integer existing = jdbc.queryForObject("SELECT count(*) FROM employee WHERE email = ?", Integer.class, email);
        if (existing == 0) {
            mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(
                    "{\"name\":\"Test %s\",\"email\":\"%s\",\"password\":\"%s\",\"department\":\"IT\"}"
                            .formatted(role, email, PASSWORD))).andExpect(status().isCreated());
        }
        jdbc.update("UPDATE employee SET role = ? WHERE email = ?", role.name(), email);
        return login(email, PASSWORD);
    }

    String login(String email, String password) throws Exception {
        String json = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.read(json, "$.token");
    }
}
