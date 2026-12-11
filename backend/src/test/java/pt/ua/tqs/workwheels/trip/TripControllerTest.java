package pt.ua.tqs.workwheels.trip;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import pt.ua.tqs.workwheels.WebSecurityTest;
import pt.ua.tqs.workwheels.auth.Role;
import pt.ua.tqs.workwheels.common.BusinessRuleException;
import pt.ua.tqs.workwheels.common.ForbiddenException;
import pt.ua.tqs.workwheels.common.NotFoundException;
import pt.ua.tqs.workwheels.hub.NearbyHubDto;

@WebMvcTest(TripController.class)
@WebSecurityTest
class TripControllerTest {

    private static final Instant TEN = Instant.parse("2026-12-01T10:00:00Z");
    private static final TripDto ACTIVE = new TripDto(7L, "SC-001", "ana@altamar.example", "WH-A", null,
            TripStatus.ACTIVE, TEN, null);
    private static final String ANA = "ana@altamar.example";
    private static final String START = """
            {"vehicleId": 1, "checklistConfirmed": true}""";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private TripService service;

    /** A logged-in caller as the resource server builds it: subject = email, authority ROLE_<role>. */
    private static JwtRequestPostProcessor caller(String email, Role role) {
        return jwt().jwt(token -> token.subject(email)).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private static JwtRequestPostProcessor ana() {
        return caller(ANA, Role.EMPLOYEE);
    }

    private static Stream<Arguments> tripEndpoints() {
        return Stream.of(
                Arguments.of(HttpMethod.POST, "/api/trips"),
                Arguments.of(HttpMethod.POST, "/api/trips/7/end"),
                Arguments.of(HttpMethod.GET, "/api/trips/7"),
                Arguments.of(HttpMethod.GET, "/api/trips/active"));
    }

    @ParameterizedTest
    @MethodSource("tripEndpoints")
    void withoutATokenEveryTripEndpointIs401AndNeverReachesTheService(HttpMethod method, String path)
            throws Exception {
        mvc.perform(request(method, path).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("authentication required"));
        verifyNoInteractions(service);
    }

    private static MockHttpServletRequestBuilder request(HttpMethod method, String path) {
        return method == HttpMethod.POST ? post(path) : get(path);
    }

    @Test
    void startReturns201WithLocationAndTheActiveTrip() throws Exception {
        when(service.start(eq(ANA), any())).thenReturn(ACTIVE);

        mvc.perform(post("/api/trips").with(ana()).contentType(MediaType.APPLICATION_JSON).content(START))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/trips/7"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.startHubCode").value("WH-A"));
    }

    @Test
    void startRejectedByARuleIs409WithTheReason() throws Exception {
        when(service.start(eq(ANA), any())).thenThrow(new BusinessRuleException("safety checklist not confirmed"));

        mvc.perform(post("/api/trips").with(ana()).contentType(MediaType.APPLICATION_JSON).content(START))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("safety checklist not confirmed"));
    }

    @Test
    void theEmployeeComesFromTheTokenNotFromTheBody() throws Exception {
        when(service.start(eq("rui@altamar.example"), any())).thenReturn(ACTIVE);

        mvc.perform(post("/api/trips").with(caller("rui@altamar.example", Role.EMPLOYEE))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"employeeEmail": "ana@altamar.example", "vehicleId": 1, "checklistConfirmed": true}"""))
                .andExpect(status().isCreated());

        verify(service).start(eq("rui@altamar.example"), eq(new StartTripRequest(1L, true)));
    }

    @Test
    void startWithoutAScooterIs422() throws Exception {
        mvc.perform(post("/api/trips").with(ana()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"checklistConfirmed": true}"""))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("vehicleId: must not be null"));
    }

    @Test
    void endReturnsTheCompletedTrip() throws Exception {
        when(service.end(eq(7L), eq(ANA), any())).thenReturn(new TripDto(7L, "SC-001", "ana@altamar.example", "WH-A",
                "PROD", TripStatus.COMPLETED, TEN, TEN.plusSeconds(420)));

        mvc.perform(post("/api/trips/7/end").with(ana()).contentType(MediaType.APPLICATION_JSON).content("{\"hubId\": 3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.endHubCode").value("PROD"));
    }

    @Test
    void endAtAFullHubIs409WithTheNearestHubsWithFreeSpace() throws Exception {
        List<NearbyHubDto> nearest = List.of(new NearbyHubDto(2L, "ADMIN", "Edifício Administrativo", 12, 129L));
        when(service.end(eq(7L), eq(ANA), any()))
                .thenThrow(new BusinessRuleException("hub full", Map.of("nearestHubs", nearest)));

        mvc.perform(post("/api/trips/7/end").with(ana()).contentType(MediaType.APPLICATION_JSON).content("{\"hubId\": 3}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("hub full"))
                .andExpect(jsonPath("$.nearestHubs[0].code").value("ADMIN"))
                .andExpect(jsonPath("$.nearestHubs[0].freeSlots").value(12))
                .andExpect(jsonPath("$.nearestHubs[0].distanceMetres").value(129));
    }

    @Test
    void endingATripOfAnotherEmployeeIs403WithAProblemDetail() throws Exception {
        when(service.end(eq(7L), eq("rui@altamar.example"), any())).thenThrow(new ForbiddenException("not your trip"));

        mvc.perform(post("/api/trips/7/end").with(caller("rui@altamar.example", Role.EMPLOYEE))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"hubId\": 3}"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.detail").value("not your trip"));
    }

    @Test
    void endWithoutAHubIs422() throws Exception {
        mvc.perform(post("/api/trips/7/end").with(ana()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("hubId: must not be null"));
    }

    @Test
    void getReturnsTheTrip() throws Exception {
        when(service.get(7L, ANA, Role.EMPLOYEE)).thenReturn(ACTIVE);

        mvc.perform(get("/api/trips/7").with(ana()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicleCode").value("SC-001"));
    }

    @Test
    void unknownTripIs404() throws Exception {
        when(service.get(99L, ANA, Role.EMPLOYEE)).thenThrow(new NotFoundException("trip not found"));

        mvc.perform(get("/api/trips/99").with(ana()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("trip not found"));
    }

    @Test
    void gettingATripOfAnotherEmployeeIs403() throws Exception {
        when(service.get(7L, "rui@altamar.example", Role.EMPLOYEE)).thenThrow(new ForbiddenException("not your trip"));

        mvc.perform(get("/api/trips/7").with(caller("rui@altamar.example", Role.EMPLOYEE)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("not your trip"));
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"OPERATOR", "ADMIN"})
    void operatorsAndAdminsAreIdentifiedByTheirRoleWhenReadingATrip(Role role) throws Exception {
        when(service.get(7L, "op@altamar.example", role)).thenReturn(ACTIVE);

        mvc.perform(get("/api/trips/7").with(caller("op@altamar.example", role)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7));
    }

    @Test
    void activeReturnsTheTripOfTheCaller() throws Exception {
        when(service.active(ANA)).thenReturn(Optional.of(ACTIVE));

        mvc.perform(get("/api/trips/active").with(ana()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void activeIs204WithoutBodyWhenTheCallerHasNoActiveTrip() throws Exception {
        when(service.active(ANA)).thenReturn(Optional.empty());

        mvc.perform(get("/api/trips/active").with(ana()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
    }
}
