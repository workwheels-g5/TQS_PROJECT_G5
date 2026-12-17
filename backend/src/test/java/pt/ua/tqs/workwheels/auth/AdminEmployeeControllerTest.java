package pt.ua.tqs.workwheels.auth;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import pt.ua.tqs.workwheels.WebSecurityTest;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.common.NotFoundException;

@WebMvcTest(AdminEmployeeController.class)
@WebSecurityTest
class AdminEmployeeControllerTest {

    private static final RequestPostProcessor ADMIN = jwt().jwt(token -> token.subject("admin@altamar.example"))
            .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private RoleService service;

    private ResultActions changeRole(long id, String body) throws Exception {
        return mvc.perform(patch("/api/admin/employees/" + id + "/role").with(ADMIN)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void changingTheRoleReturns200WithTheEmployee() throws Exception {
        when(service.changeRole(7L, Role.OPERATOR, "admin@altamar.example"))
                .thenReturn(new EmployeeDto(7L, "Ana Silva", "ana@altamar.example", "HR", Role.OPERATOR));

        changeRole(7, "{\"role\":\"OPERATOR\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.role").value("OPERATOR"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void theActingAdminIsTheSubjectOfTheToken() throws Exception {
        when(service.changeRole(any(), any(), any()))
                .thenReturn(new EmployeeDto(7L, "Ana Silva", "ana@altamar.example", "HR", Role.ADMIN));

        changeRole(7, "{\"role\":\"ADMIN\"}").andExpect(status().isOk());

        verify(service).changeRole(eq(7L), eq(Role.ADMIN), eq("admin@altamar.example"));
    }

    @Test
    void unknownEmployeeIs404() throws Exception {
        when(service.changeRole(eq(99L), any(), any())).thenThrow(new NotFoundException("employee 99 not found"));

        changeRole(99, "{\"role\":\"OPERATOR\"}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("employee 99 not found"));
    }

    @Test
    void ownRoleIs409() throws Exception {
        when(service.changeRole(any(), any(), any()))
                .thenThrow(new BusinessRuleException("an admin cannot change their own role"));

        changeRole(1, "{\"role\":\"EMPLOYEE\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("an admin cannot change their own role"));
    }

    @Test
    void missingRoleIs422() throws Exception {
        changeRole(7, "{}")
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail", containsString("role")));
        verifyNoInteractions(service);
    }

    @Test
    void blankRoleIs422() throws Exception {
        changeRole(7, "{\"role\":\"\"}").andExpect(status().is(422));
        verifyNoInteractions(service);
    }

    @Test
    void unknownRoleIs422() throws Exception {
        changeRole(7, "{\"role\":\"SUPERUSER\"}")
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail", containsString("unknown role")));
        verifyNoInteractions(service);
    }
}
