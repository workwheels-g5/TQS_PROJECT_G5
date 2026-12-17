package pt.ua.tqs.workwheels.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import pt.ua.tqs.workwheels.TestcontainersConfiguration;

/** Full stack: HTTP -> service -> JPA -> Flyway-migrated PostgreSQL (Testcontainers). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuthApiIT {

    private static final String PASSWORD = "s3cret-pass";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Value("${workwheels.jwt.secret}")
    private String jwtSecret;

    @BeforeEach
    @AfterEach
    void emptyEmployees() {
        jdbc.execute("DELETE FROM employee");
    }

    private ResultActions register(String email, String password) throws Exception {
        String body = "{\"name\":\"Ana Silva\",\"email\":\"%s\",\"password\":\"%s\",\"department\":\"HR\"}"
                .formatted(email, password);
        return mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions login(String email, String password) throws Exception {
        String body = "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password);
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void registerThenLoginReturnsAToken() throws Exception {
        register("ana@altamar.example", PASSWORD)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.role").value("EMPLOYEE"))
                .andExpect(jsonPath("$.password").doesNotExist());

        login("ana@altamar.example", PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void passwordIsStoredAsABcryptHash() throws Exception {
        register("ana@altamar.example", PASSWORD).andExpect(status().isCreated());

        String stored = jdbc.queryForObject("SELECT password_hash FROM employee WHERE email = ?", String.class,
                "ana@altamar.example");

        assertThat(stored).startsWith("$2").isNotEqualTo(PASSWORD).doesNotContain(PASSWORD);
    }

    @Test
    void emailIsStoredInLowerCase() throws Exception {
        register("Ana@Altamar.Example", PASSWORD).andExpect(status().isCreated());

        Integer rows = jdbc.queryForObject("SELECT count(*) FROM employee WHERE email = 'ana@altamar.example'",
                Integer.class);

        assertThat(rows).isEqualTo(1);
    }

    @Test
    void sameEmailInAnotherCaseIsAConflict() throws Exception {
        register("ana@altamar.example", PASSWORD).andExpect(status().isCreated());

        register("Ana@altamar.example", PASSWORD)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("email already registered"));
    }

    @Test
    void emailFromAnotherDomainIsRejected() throws Exception {
        register("ana@gmail.com", PASSWORD).andExpect(status().is(422));
    }

    @Test
    void loginIsCaseInsensitiveOnTheEmail() throws Exception {
        register("ana@altamar.example", PASSWORD).andExpect(status().isCreated());

        login("ANA@altamar.example", PASSWORD).andExpect(status().isOk());
    }

    @Test
    void wrongPasswordAndUnknownEmailGetTheSame401() throws Exception {
        register("ana@altamar.example", PASSWORD).andExpect(status().isCreated());

        login("ana@altamar.example", "wrong-password")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("invalid email or password"))
                .andExpect(jsonPath("$.token").doesNotExist());
        login("nobody@altamar.example", PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("invalid email or password"));
    }

    @Test
    void returnedTokenVerifiesWithTheConfiguredSecretAndHasTheEmployeeRole() throws Exception {
        register("ana@altamar.example", PASSWORD).andExpect(status().isCreated());

        String json = login("ana@altamar.example", PASSWORD).andReturn().getResponse().getContentAsString();
        SignedJWT jwt = SignedJWT.parse(JsonPath.read(json, "$.token"));

        assertThat(jwt.verify(new MACVerifier(jwtSecret))).isTrue();
        assertThat(jwt.getJWTClaimsSet().getStringClaim("role")).isEqualTo("EMPLOYEE");
        assertThat(jwt.getJWTClaimsSet().getSubject()).isEqualTo("ana@altamar.example");
    }
}
