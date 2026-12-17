package pt.ua.tqs.workwheels.trip;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import pt.ua.tqs.workwheels.WebSecurityTest;
import pt.ua.tqs.workwheels.auth.Role;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.common.ForbiddenException;
import pt.ua.tqs.workwheels.common.NotFoundException;

@WebMvcTest(ReservationController.class)
@WebSecurityTest
class ReservationControllerTest {

    private static final String INES = "ines@altamar.example";
    private static final String BODY = "{\"vehicleId\": 1}";
    private static final Instant TEN = Instant.parse("2026-12-01T10:00:00Z");
    private static final ReservationDto ACTIVE = new ReservationDto(5L, 1L, "SC-001", INES,
            ReservationStatus.ACTIVE, TEN, TEN.plusSeconds(600));

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ReservationService service;

    /** A logged-in caller as the resource server builds it: subject = email, authority ROLE_<role>. */
    private static JwtRequestPostProcessor caller(String email, Role role) {
        return jwt().jwt(token -> token.subject(email)).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private static JwtRequestPostProcessor ines() {
        return caller(INES, Role.EMPLOYEE);
    }

    @Test
    void reserveReturns201WithLocationAndTheExpiryTime() throws Exception {
        when(service.reserve(INES, 1L)).thenReturn(ACTIVE);

        reserve(BODY)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/reservations/5"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.vehicleCode").value("SC-001"))
                .andExpect(jsonPath("$.expiresAt").value("2026-12-01T10:10:00Z"));
    }

    @Test
    void theEmployeeComesFromTheTokenNotFromTheBody() throws Exception {
        when(service.reserve(INES, 1L)).thenReturn(ACTIVE);

        reserve("{\"employeeEmail\": \"rui@altamar.example\", \"vehicleId\": 1}").andExpect(status().isCreated());

        verify(service).reserve(INES, 1L);
    }

    @Test
    void reserveRefusedByARuleIs409WithTheReason() throws Exception {
        when(service.reserve(INES, 1L)).thenThrow(new BusinessRuleException("department quota"));

        reserve(BODY)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("department quota"));
    }

    @Test
    void reserveWithoutAScooterIs422() throws Exception {
        reserve("{}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("vehicleId: must not be null"));
        verifyNoInteractions(service);
    }

    @Test
    void reserveWithoutATokenIs401AndNeverReachesTheService() throws Exception {
        mvc.perform(post("/api/reservations").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("authentication required"));
        verifyNoInteractions(service);
    }

    @Test
    void readingWithoutATokenIs401AndNeverReachesTheService() throws Exception {
        mvc.perform(get("/api/reservations/5"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("authentication required"));
        verifyNoInteractions(service);
    }

    @Test
    void getReturnsTheReservationOfTheCaller() throws Exception {
        when(service.get(5L, INES, Role.EMPLOYEE)).thenReturn(ACTIVE);

        mvc.perform(get("/api/reservations/5").with(ines()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void getUnknownReservationIs404() throws Exception {
        when(service.get(99L, INES, Role.EMPLOYEE))
                .thenThrow(new NotFoundException("reservation 99 not found"));

        mvc.perform(get("/api/reservations/99").with(ines())).andExpect(status().isNotFound());
    }

    @Test
    void readingAReservationOfAnotherEmployeeIs403() throws Exception {
        when(service.get(5L, "rui@altamar.example", Role.EMPLOYEE))
                .thenThrow(new ForbiddenException("not your reservation"));

        mvc.perform(get("/api/reservations/5").with(caller("rui@altamar.example", Role.EMPLOYEE)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("not your reservation"));
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"OPERATOR", "ADMIN"})
    void operatorsAndAdminsAreIdentifiedByTheirRoleWhenReading(Role role) throws Exception {
        when(service.get(5L, "op@altamar.example", role)).thenReturn(ACTIVE);

        mvc.perform(get("/api/reservations/5").with(caller("op@altamar.example", role)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void activeReturnsTheReservationOfTheCaller() throws Exception {
        when(service.active(INES)).thenReturn(Optional.of(ACTIVE));

        mvc.perform(get("/api/reservations/active").with(ines()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void activeIs204WithoutBodyWhenTheCallerHasNoActiveReservation() throws Exception {
        when(service.active(INES)).thenReturn(Optional.empty());

        mvc.perform(get("/api/reservations/active").with(ines()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
    }

    @Test
    void cancelReturnsTheCancelledReservation() throws Exception {
        when(service.cancel(5L, INES)).thenReturn(new ReservationDto(5L, 1L, "SC-001", INES,
                ReservationStatus.CANCELLED, TEN, TEN.plusSeconds(600)));

        mvc.perform(post("/api/reservations/5/cancel").with(ines()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void cancellingAReservationThatEndedIs409() throws Exception {
        when(service.cancel(5L, INES)).thenThrow(new BusinessRuleException("reservation not active"));

        mvc.perform(post("/api/reservations/5/cancel").with(ines()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("reservation not active"));
    }

    private ResultActions reserve(String body) throws Exception {
        return mvc.perform(post("/api/reservations").with(ines()).contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }
}
