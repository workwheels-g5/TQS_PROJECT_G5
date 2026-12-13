package pt.ua.tqs.workwheels.auth;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import pt.ua.tqs.workwheels.WebSecurityTest;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.common.InvalidCredentialsException;

@WebMvcTest(AuthController.class)
@WebSecurityTest
class AuthControllerTest {

    private static final String VALID_REGISTRATION =
            "{\"name\":\"Ana Silva\",\"email\":\"ana@altamar.example\",\"password\":\"s3cret-pass\","
                    + "\"department\":\"HR\"}";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AuthService service;

    private ResultActions register(String json) throws Exception {
        return mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions login(String json) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static String registration(String name, String email, String password, String department) {
        return "{\"name\":\"%s\",\"email\":\"%s\",\"password\":\"%s\",\"department\":\"%s\"}"
                .formatted(name, email, password, department);
    }

    @Test
    void registerReturns201WithTheEmployeeAndNoPassword() throws Exception {
        when(service.register(any()))
                .thenReturn(new EmployeeDto(7L, "Ana Silva", "ana@altamar.example", "HR", Role.EMPLOYEE));

        register(VALID_REGISTRATION)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.name").value("Ana Silva"))
                .andExpect(jsonPath("$.email").value("ana@altamar.example"))
                .andExpect(jsonPath("$.department").value("HR"))
                .andExpect(jsonPath("$.role").value("EMPLOYEE"))
                .andExpect(content().string(not(containsString("assword"))));
    }

    @Test
    void emptyNameIs422() throws Exception {
        register(registration("", "ana@altamar.example", "s3cret-pass", "HR"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail", containsString("name")));
        verifyNoInteractions(service);
    }

    @Test
    void nameOf256CharactersIs422() throws Exception {
        register(registration("n".repeat(256), "ana@altamar.example", "s3cret-pass", "HR"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail", containsString("name")));
    }

    @Test
    void emailFromAnotherDomainIs422WithAClearMessage() throws Exception {
        register(registration("Ana", "ana@gmail.com", "s3cret-pass", "HR"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail", containsString("only @altamar.example emails are accepted")));
        verifyNoInteractions(service);
    }

    @Test
    void malformedEmailIs422() throws Exception {
        register(registration("Ana", "not-an-email", "s3cret-pass", "HR"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail", containsString("email")));
    }

    @Test
    void passwordWith7CharactersIs422() throws Exception {
        register(registration("Ana", "ana@altamar.example", "1234567", "HR"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail", containsString("password")));
    }

    @Test
    void passwordWith73CharactersIs422() throws Exception {
        register(registration("Ana", "ana@altamar.example", "p".repeat(73), "HR"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail", containsString("password")));
    }

    @Test
    void emptyDepartmentIs422() throws Exception {
        register(registration("Ana", "ana@altamar.example", "s3cret-pass", ""))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail", containsString("department")));
    }

    @Test
    void duplicateEmailIs409() throws Exception {
        when(service.register(any())).thenThrow(new BusinessRuleException("email already registered"));

        register(VALID_REGISTRATION)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("email already registered"));
    }

    @Test
    void raceOnTheUniqueEmailIndexIs409() throws Exception {
        when(service.register(any())).thenThrow(new DataIntegrityViolationException("uq_employee_email"));

        register(VALID_REGISTRATION).andExpect(status().isConflict());
    }

    @Test
    void loginReturns200WithTheToken() throws Exception {
        when(service.login(any())).thenReturn(new LoginResponse("the.jwt.token"));

        login("{\"email\":\"ana@altamar.example\",\"password\":\"s3cret-pass\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("the.jwt.token"));
    }

    @Test
    void invalidCredentialsIs401WithAProblemDetail() throws Exception {
        when(service.login(any())).thenThrow(new InvalidCredentialsException());

        login("{\"email\":\"ana@altamar.example\",\"password\":\"wrong\"}")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("invalid email or password"))
                .andExpect(jsonPath("$.token").doesNotExist());
    }

    @Test
    void loginWithoutPasswordIs422() throws Exception {
        login("{\"email\":\"ana@altamar.example\",\"password\":\"\"}")
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail", containsString("password")));
        verifyNoInteractions(service);
    }
}
